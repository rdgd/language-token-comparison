{
  description = "Toolchains for running and counting the token comparison";

  inputs = {
    nixpkgs-linux.url = "github:NixOS/nixpkgs/nixos-26.05";
    # 26.05 is the last release that supports x86_64-darwin.
    nixpkgs-darwin.url = "github:NixOS/nixpkgs/nixpkgs-26.05-darwin";
  };

  outputs = { nixpkgs-linux, nixpkgs-darwin, ... }:
    let
      systems = {
        x86_64-linux = nixpkgs-linux;
        aarch64-linux = nixpkgs-linux;
        x86_64-darwin = nixpkgs-darwin;
        aarch64-darwin = nixpkgs-darwin;
      };
      forAll = f: builtins.mapAttrs (system: nixpkgs: f nixpkgs.legacyPackages.${system}) systems;
    in {
      devShells = forAll (pkgs: {
        default = pkgs.mkShell {
          packages = with pkgs; [
            (clojure.override { jdk = jdk21; })
            jdk21
            python313
            uv
            nodejs_24
            go_1_26
            ruby_3_3
            curl
          ];
          UV_PYTHON_DOWNLOADS = "never";
        };
      });
    };
}
