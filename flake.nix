{
  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixpkgs-unstable";
    flake-parts.url = "github:hercules-ci/flake-parts";
  };

  outputs =
    inputs@{ flake-parts, ... }:
    flake-parts.lib.mkFlake { inherit inputs; } {
      systems = [
        "x86_64-linux"
        "aarch64-linux"
      ];

      perSystem =
        { lib, pkgs, ... }:
        {
          devShells.default = pkgs.mkShell {
            packages = import ./nix/packages.nix pkgs;
          };

          packages = lib.optionalAttrs pkgs.stdenv.hostPlatform.isLinux {
            image = import ./nix/image.nix {
              inherit pkgs;
              inherit (inputs) nixpkgs;
            };
          };
        };
    };
}
