#!/usr/bin/env python3
"""Check that the release JAR holds the extension and its wordlists, and nothing Burp or the tests provide."""

from pathlib import Path
import struct
import sys
import zipfile

JAR = Path("build/libs/ParaM0w0le.jar")
MAIN = "com/trntd/param0w0le/ParaM0w0leExtension.class"
JAVA_21 = 65


def main() -> int:
    version = sys.argv[1]
    if not JAR.is_file():
        print(f"{JAR} was not built", file=sys.stderr)
        return 1

    with zipfile.ZipFile(JAR) as archive:
        names = set(archive.namelist())
        manifest = archive.read("META-INF/MANIFEST.MF").decode()
        java = struct.unpack(">H", archive.read(MAIN)[6:8])[0] if MAIN in names else None

    # LICENSE-param-miner.txt has to ship with the wordlists taken from Param Miner.
    lists = {f"wordlists/{p.name}" for p in Path("src/main/resources/wordlists").iterdir()}
    wrong = [f"missing {n}" for n in sorted(({MAIN, "wordlists/LICENSE-param-miner.txt"} | lists) - names)]
    wrong += [f"should not be inside: {n}" for n in sorted(names) if n.startswith(("burp/api/", "org/junit/", "org/opentest4j/"))][:20]
    if java is not None and java != JAVA_21:
        wrong.append(f"built for class version {java}, Burp needs {JAVA_21} (Java 21)")
    if f"Implementation-Version: {version}" not in manifest.splitlines():
        wrong.append(f"the manifest does not say version {version}")

    if wrong:
        print("Bad JAR:", *wrong, sep="\n  ", file=sys.stderr)
        return 1
    print(f"{JAR} is good: version {version}, {len(names)} entries, Java 21")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
