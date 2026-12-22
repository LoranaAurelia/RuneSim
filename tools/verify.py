"""Check that a single JAR works across all three compile targets."""
import json
import sys
from pathlib import Path
from zipfile import ZipFile

project = Path(__file__).resolve().parents[1]
root = project / "build/release"
expected = json.loads((project / "src/main/resources/fabric.mod.json").read_bytes())["version"]
baseline = None
for version in ("26.1", "26.2", "26.3"):
    jar = root / version / "libs" / f"runesim-{expected}.jar"
    with ZipFile(jar) as z:
        files = {name: z.read(name) for name in z.namelist() if name != "META-INF/MANIFEST.MF"}
    mod = json.loads(files["fabric.mod.json"])
    if jar.name != f"runesim-{mod['version']}.jar":
        raise SystemExit("Gradle and fabric.mod.json disagree")
    if len(sys.argv) > 1 and sys.argv[1] != "v" + mod["version"].split("+")[0]:
        raise SystemExit("Tag does not match mod version")
    if baseline is not None and files != baseline:
        raise SystemExit(f"Different class files or resources for {version}")
    baseline = files
    print("Verified", jar.name, version)
