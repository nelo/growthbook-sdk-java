{
  description = "Nelo fork of growthbook-sdk-java — build & publish the upstream artifact on JDK 17";

  inputs = {
    /**
      Prefer DeterminateSystem's nixpkgs-weekly flake over nixpkgs-unstable.
      This lagging flake is bumped weekly to reduce the likelihood an update is breaking.
      As such it also provides a significantly better cache-hit rate.
    */
    nixpkgs.url = "https://flakehub.com/f/DeterminateSystems/nixpkgs-weekly/0.1.995785.tar.gz";
    flake-utils.url = "github:numtide/flake-utils";
  };

  outputs =
    { self, nixpkgs, flake-utils }:
    flake-utils.lib.eachDefaultSystem (
      system:
      let
        pkgs = import nixpkgs { inherit system; };
      in
      {
        devShells.default = pkgs.mkShell {
          # This SDK builds with its bundled Gradle 7.5.1 wrapper, which only runs on
          # JDK <= 18. JDK 17 is the LTS in that range. The resulting Java-8 bytecode
          # runs fine on the JDK 25 API service that consumes this artifact.
          packages = [ pkgs.jdk17 ];
          shellHook = ''
            export JAVA_HOME="${pkgs.jdk17.home}"
          '';
        };
      }
    );
}
