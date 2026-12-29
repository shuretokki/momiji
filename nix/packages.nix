pkgs:

# Add each tool of this project here. Pin the same tool in .config/mise.toml.
[
  pkgs.actionlint
  pkgs.cdxgen
  pkgs.cyclonedx-cli
  pkgs.copier
  pkgs.deadnix
  pkgs.git
  pkgs.gitleaks
  pkgs.just
  pkgs.just-lsp
  (pkgs.callPackage ./pkgs/just-shellcheck.nix { })
  pkgs.lychee
  pkgs.maestro
  pkgs.nixfmt
  pkgs.pinact
  pkgs.prek
  pkgs.python3
  pkgs.reuse
  pkgs.rumdl
  pkgs.shellcheck
  pkgs.statix
  pkgs.typos
  pkgs.uv
  pkgs.yamllint
  pkgs.zizmor
  (pkgs.callPackage ./pkgs/specscore.nix { })
  pkgs.beads
  pkgs.bun
  pkgs.coreutils
  pkgs.nodejs
  pkgs.jdk21
  pkgs.semgrep
  pkgs.knope
]
