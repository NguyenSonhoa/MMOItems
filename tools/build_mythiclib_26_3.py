"""Build the companion for Paper 26.3 without modifying an installed plugin or Maven cache."""
import hashlib
import os
import shutil
import subprocess
import tempfile
import urllib.request
import zipfile
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
WRAPPER = "io/lumine/mythic/lib/version/wrapper/VersionWrapper_26_1_2"
CLASS = WRAPPER + "$CraftNBTItem.class"
ML_COMMIT = "9a37da4709181f47bf91ea3269d1fb748f62d61e"
PAPER_SHA = "7b1ede07ecd07adea3b6fa1f6438a4e05c9ad7884306f9f91529e702be66c425"


def fetch(url, digest):
    request = urllib.request.Request(url, headers={
        "User-Agent": "TuTien-MMOItems-build/1.0 (https://github.com/NguyenSonhoa)"
    })
    with urllib.request.urlopen(request, timeout=90) as response:
        data = response.read()
    if hashlib.sha256(data).hexdigest() != digest:
        raise ValueError(f"Unexpected SHA-256 for {url}")
    return data


def tool(name):
    home = os.environ.get("JAVA_HOME")
    exe = shutil.which(name, path=str(Path(home) / "bin") if home else None)
    if not exe:
        raise RuntimeError(f"Cannot find {name}. Set JAVA_HOME to JDK 25.")
    return exe


def build(work):
    java, javac = tool("java"), tool("javac")
    source = fetch(
        f"https://gitlab.com/phoenix-dvpmt/mythiclib/-/raw/{ML_COMMIT}/"
        f"mythiclib-v26_1_2/src/main/java/{WRAPPER}.java",
        "6d8ca464470810eac4ca0a76a875e871be35dd7caa53212281c341aa7b7ea2d3",
    )
    old = b"return CraftItemStack.asCraftMirror(nms);"
    if source.count(old) != 1:
        raise ValueError("Unexpected MythicLib item conversion")
    unit = Path(WRAPPER).name + ".java"
    (work / unit).write_bytes(source.replace(old, b"return CraftItemStack.asBukkitMirror(nms);"))
    base = work / "upstream.jar"
    base.write_bytes(fetch(
        "https://nexus.phoenixdevt.fr/repository/maven-public/io/lumine/MythicLib-dist/"
        "1.7.1-SNAPSHOT/MythicLib-dist-1.7.1-20260821.190929-108.jar",
        "225aa7f75d4e6e6ae6b3ad87a7ca678c025c027f00374ab1062275d24f3a73c9",
    ))
    (work / "paper.jar").write_bytes(fetch(
        f"https://fill-data.papermc.io/v1/objects/{PAPER_SHA}/paper-26.3-277.jar", PAPER_SHA
    ))
    # Obtain the mapped classes without starting Minecraft or touching a world.
    subprocess.run([java, "-Dpaperclip.patchonly=true", "-jar", "paper.jar"], cwd=work, check=True)
    jars = ["upstream.jar", "versions/26.3/paper-26.3.jar"]
    jars.extend(sorted(p.relative_to(work).as_posix() for p in (work / "libraries").rglob("*.jar")))
    subprocess.run([javac, "-proc:none", "-encoding", "UTF-8", "--release", "25",
                    "-cp", os.pathsep.join(jars), "-d", ".", unit], cwd=work, check=True)

    # All other entries, including the other wrappers, stay byte-for-byte identical.
    candidate = work / "MythicLib-1.7.1-paper26.3-r1.jar"
    with zipfile.ZipFile(base) as src, zipfile.ZipFile(candidate, "w") as dest:
        for entry in src.infolist():
            data = (work / CLASS).read_bytes() if entry.filename == CLASS else src.read(entry)
            dest.writestr(entry, data)
    with zipfile.ZipFile(base) as src, zipfile.ZipFile(candidate) as dest:
        changed = [name for name in src.namelist() if src.read(name) != dest.read(name)]
        if src.namelist() != dest.namelist() or changed != [CLASS]:
            raise ValueError(f"Unexpected changes: {changed}")
    target = ROOT / "target" / "paper-26.3"
    target.mkdir(parents=True, exist_ok=True)
    output = target / candidate.name
    shutil.copyfile(candidate, output)
    print(hashlib.sha256(output.read_bytes()).hexdigest(), output)


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(prefix="ml263-") as folder:
        build(Path(folder))
