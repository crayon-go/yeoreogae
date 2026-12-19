"""Check a local Play build without installing or uploading it. Run from the repository root."""
import argparse
from pathlib import Path
from xml.etree import ElementTree as ET
import re
import struct
import subprocess
import zipfile


def require(condition, detail):
    if not condition:
        raise SystemExit("FAIL " + detail)


def manifest(bundle):
    cmd = [
        "java",
        "-jar",
        "tools/bundletool.jar",
        "dump",
        "manifest",
        "--bundle=" + str(bundle),
    ]
    return ET.fromstring(subprocess.check_output(cmd))


def signer(bundle):
    text = subprocess.check_output(
        ["keytool", "-J-Duser.language=en", "-printcert", "-jarfile", str(bundle)],
        text=True,
    )
    matches = re.findall(r"SHA256: ([0-9A-F:]+)", text)
    require(len(matches) == 1, "expected one signing certificate")
    return matches[0]


def validate_elf(data, filename):
    require(
        data[:6] == b"\x7fELF\x02\x01", filename + " expected 64-bit little-endian ELF"
    )
    offset = struct.unpack_from("<Q", data, 32)[0]
    size, count = struct.unpack_from("<HH", data, 54)
    loads = 0
    for idx in range(count):
        typ, _, off, addr, _, _, _, alignment = struct.unpack_from(
            "<IIQQQQQQ", data, offset + idx * size
        )
        if typ == 1:
            loads += 1
            require(
                alignment >= 16384 and (addr - off) % 16384 == 0,
                filename + " requires 16 KB alignment",
            )
    require(loads > 0, filename + " missing load segments")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("build", type=Path, help="app build directory")
    parser.add_argument("prior", type=Path, help="previously submitted Play AAB")
    args = parser.parse_args()
    root = args.build
    aab = root / "outputs/bundle/playRelease/yeoreogae-play-release.aab"
    require(
        aab.is_file() and args.prior.is_file(),
        "both new and prior AAB files must exist",
    )
    require(not aab.samefile(args.prior), "a separate previous AAB is required")
    subprocess.run(
        ["java", "-jar", "tools/bundletool.jar", "validate", "--bundle=" + str(aab)],
        stdout=subprocess.DEVNULL,
        check=True,
    )
    verify = subprocess.check_output(
        ["jarsigner", "-J-Duser.language=en", "-verify", str(aab)], text=True
    )
    require(
        "jar verified." in verify and "unsigned entries" not in verify,
        "signature verification",
    )
    require(
        signer(aab) == signer(args.prior), "compare the signer with the previous upload"
    )
    print("OK bundle validation and matching upload certificate")
    android = "{http://schemas.android.com/apk/res/android}"
    new, old = manifest(aab), manifest(args.prior)
    code = int(new.get(android + "versionCode"))
    previous = int(old.get(android + "versionCode"))
    require(
        new.get("package") == old.get("package") == "com.mintchoco.yeoreogae",
        "package mismatch",
    )
    app = new.find("application")
    require(
        app.get(android + "debuggable", "false") == "false"
        and app.get(android + "allowBackup") == "false",
        "debug or backup enabled",
    )
    appid = next(
        m.get(android + "value")
        for m in app.findall("meta-data")
        if m.get(android + "name") == "com.google.android.gms.ads.APPLICATION_ID"
    )
    require(
        appid == "ca-app-pub-7394067648690237~4800432230", "unexpected AdMob app ID"
    )
    print(
        "OK",
        new.get("package"),
        new.get(android + "versionName"),
        code,
        "SDK",
        new.find("uses-sdk").get(android + "targetSdkVersion"),
    )
    for variant in ("personal/debug", "play/debug", "play/release"):
        source = (
            root
            / "generated/source/buildConfig"
            / variant
            / "kr/yeoreogae/BuildConfig.java"
        ).read_text()
        units = dict(re.findall(r'String (AD_\w+) = "([^"]+)"', source))
        require(
            set(units)
            == {
                "AD_BANNER_HOME",
                "AD_BANNER_ADD",
                "AD_BANNER_HELP",
                "AD_BANNER_SETTINGS",
                "AD_INTERSTITIAL",
                "AD_REWARDED",
            },
            variant + " unit list",
        )
        require(
            ("PERSONAL_BUILD = true;" in source) == variant.startswith("personal/"),
            variant + " flavor",
        )
        prefix = (
            appid.split("~")[0]
            if variant.endswith("release")
            else "ca-app-pub-3940256099942544"
        )
        require(
            all(x.startswith(prefix + "/") for x in units.values()),
            variant + " publisher",
        )
    require(len(set(units.values())) == 6, "distinct release units")
    with zipfile.ZipFile(aab) as bundle:
        dex = b"".join(
            bundle.read(n)
            for n in bundle.namelist()
            if n.startswith("base/dex/") and n.endswith(".dex")
        )
        require(
            all(unit.encode() in dex for unit in units.values()), "release DEX ad units"
        )
        libs = [
            n
            for n in bundle.namelist()
            if n.startswith("base/lib/") and n.endswith(".so")
        ]
        require(bool(libs), "native libraries missing")
        for lib in libs:
            validate_elf(bundle.read(lib), lib)
        print(
            "OK six production units, debug test IDs, 16 KB ELF alignment",
            len(libs),
            "libraries",
            sorted({n.split("/")[2] for n in libs}),
        )
    for variant in ("Play", "Personal"):
        suites = [
            ET.parse(p).getroot()
            for p in (
                root / "test-results" / ("test" + variant + "DebugUnitTest")
            ).glob("TEST-*.xml")
        ]
        require(
            suites
            and not any(
                int(s.get(k, 0))
                for s in suites
                for k in ("failures", "errors", "skipped")
            ),
            variant + " tests",
        )
        total = sum(int(s.get("tests")) for s in suites)
        require(total > 0, variant + " empty test results")
        print("OK", variant, "unit tests", total)
    report = (
        (root / "reports/lint-results-playRelease.txt")
        .read_text()
        .strip()
        .splitlines()[-1]
    )
    require(
        report.startswith("0 errors,") or report.startswith("No issues found"), report
    )
    print("OK lint", report)
    require(
        code > previous, f"upload needs versionCode above {previous} (local {code})"
    )
    print(
        "OK local version comparison. Check the highest code on all Play tracks separately."
    )


if __name__ == "__main__":
    main()
