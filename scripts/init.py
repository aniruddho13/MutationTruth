from pathlib import Path
import secrets

config = Path(".env")
if not config.exists():
    config.write_text(
        Path(".env.example")
        .read_text()
        .replace("PASSWORD=\n", "PASSWORD=" + secrets.token_hex(20) + "\n", 1)
        .replace("PASSWORD=\n", "PASSWORD=" + secrets.token_hex(20) + "\n")
    )
    config.chmod(0o600)
