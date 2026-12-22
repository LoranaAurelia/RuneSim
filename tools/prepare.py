"""Fetch the pinned OneConfig compile API without bundling it in RuneSim."""
from hashlib import sha512
from io import BytesIO
from pathlib import Path
from urllib.request import Request, urlopen
from zipfile import ZipFile

url = "https://cdn.modrinth.com/data/AibBIVmj/versions/7br1j3mt/OneConfig-26.2-fabric-1.11.0.jar"
digest = "c4c9bed3005f175eda542ca926a007453c5ada8a5335a18fc2f693f5054d2ed6a6667f7cc8173023c09aa658f1f57f1f8fa5387b95bc67ebfe44c315f8224626"
libs = Path(__file__).resolve().parents[1] / "libs"
with urlopen(Request(url, headers={"User-Agent": "LoranaAurelia/RuneSim build"}), timeout=90) as response:
    data = response.read()
if sha512(data).hexdigest() != digest:
    raise SystemExit("OneConfig SHA-512 mismatch")
libs.mkdir(exist_ok=True)
with ZipFile(BytesIO(data)) as archive:
    for module in ("config", "config-impl", "ui"):
        path = libs / f"{module}-1.11.0.jar"
        content = archive.read("META-INF/jars/" + path.name)
        if path.exists():
            if path.read_bytes() != content:
                raise SystemExit(f"Unexpected existing file: {path}")
        else:
            with path.open("xb") as output:
                output.write(content)
        print("Verified", path.name)
