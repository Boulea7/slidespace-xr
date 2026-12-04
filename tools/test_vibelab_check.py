#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
test_vibelab_check.py — tools/vibelab_check.py 的 unittest 测试。

所有夹具仓库都在 tempfile 临时目录中生成，不依赖任何外部仓库或网络；
图片头用 struct/zlib 手工合成（不依赖 Pillow），APK 用 zipfile + 合成 ELF。

运行:
    python3 -I tools/test_vibelab_check.py
    python3 -I -m unittest discover -s tools -p 'test_*.py' -v
"""

from __future__ import annotations

import io
import json
import os
import re
import struct
import subprocess
import sys
import tempfile
import time
import unittest
import zipfile
import zlib
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

TOOLS_DIR = Path(__file__).resolve().parent
STARTER_ROOT = TOOLS_DIR.parent
sys.path.insert(0, str(TOOLS_DIR))

import vibelab_check as vc  # noqa: E402


# ---------------------------------------------------------------------------
# 合成媒体 / ELF / 夹具仓库
# ---------------------------------------------------------------------------

def make_png(width: int, height: int) -> bytes:
    """生成带正确 IHDR 尺寸与 CRC 的最小 PNG（无 IDAT 真实图像也能被头解析器读取）。"""
    def chunk(kind: bytes, data: bytes) -> bytes:
        return (
            struct.pack(">I", len(data))
            + kind
            + data
            + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)
        )

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)  # 8-bit RGB
    raw = b"".join(b"\x00" + b"\x00" * (width * 3) for _ in range(height))
    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )


def make_jpeg(width: int, height: int) -> bytes:
    """生成含 APP0 + SOF0（指定宽高）+ EOI 的最小 JPEG 头字节。"""
    app0_payload = b"JFIF\x00\x01\x01\x00\x00\x01\x00\x01\x00\x00"
    app0 = b"\xff\xe0" + struct.pack(">H", len(app0_payload) + 2) + app0_payload
    sof_payload = (
        bytes([8])                      # precision
        + struct.pack(">HH", height, width)
        + bytes([3])                    # num components
        + bytes([1, 0x11, 0x00])        # component 1
        + bytes([2, 0x11, 0x00])        # component 2
        + bytes([3, 0x11, 0x00])        # component 3
    )
    sof0 = b"\xff\xc0" + struct.pack(">H", len(sof_payload) + 2) + sof_payload
    return b"\xff\xd8" + app0 + sof0 + b"\xff\xd9"


def make_elf64(align: int, machine: int = 183) -> bytes:
    """生成含单个 PT_LOAD（p_align=align）的最小 ELF64 小端字节。"""
    ident = b"\x7fELF" + bytes([2, 1, 1, 0]) + b"\x00" * 8
    ehdr = bytearray(64)
    ehdr[0:16] = ident
    struct.pack_into("<H", ehdr, 16, 3)          # e_type = ET_DYN
    struct.pack_into("<H", ehdr, 18, machine)   # e_machine = EM_AARCH64
    struct.pack_into("<I", ehdr, 20, 1)          # e_version
    struct.pack_into("<Q", ehdr, 32, 64)         # e_phoff
    struct.pack_into("<H", ehdr, 52, 64)         # e_ehsize
    struct.pack_into("<H", ehdr, 54, 56)         # e_phentsize
    struct.pack_into("<H", ehdr, 56, 1)           # e_phnum
    phdr = bytearray(56)
    struct.pack_into("<I", phdr, 0, 1)           # p_type = PT_LOAD
    struct.pack_into("<I", phdr, 4, 5)           # p_flags = R+X
    struct.pack_into("<Q", phdr, 8, 0)           # p_offset
    struct.pack_into("<Q", phdr, 16, 0)          # p_vaddr
    struct.pack_into("<Q", phdr, 24, 0)          # p_paddr
    struct.pack_into("<Q", phdr, 32, 120)        # p_filesz
    struct.pack_into("<Q", phdr, 40, 120)        # p_memsz
    struct.pack_into("<Q", phdr, 48, align)      # p_align
    return bytes(ehdr) + bytes(phdr)


VALID_YAML = """\
app:
  id: null
  name: "Fixture App"
  slogan: "A tiny fixture repository for checker tests."
  description: |
    Fixture description with enough text to pass limits.
    - first verified capability
    - second verified capability
  tags:
    - vibelab_server_vibe_app_tag_utility
  category: application
  icon: store/icon-1024.png
  landscape: store/poster-2560x1440.jpg
  detail_images:
    - store/detail-1.jpg
  videos: []
version:
  name: "1.0.0"
  notes: |
    Initial fixture release notes.
build:
  repo_url: https://github.com/example/fixture-app
  repo_visibility: public
  tech_stack: android_spatial
  ai_tool: "Claude Code"
  ai_model: "fixture-test-model-1"
  features:
    - controller_support
  teammates: []
  working_dir: "."
  command: "./gradlew assembleRelease"
  apk_path: "app/build/outputs/apk/release/app-release-unsigned.apk"
  abi:
    - "arm64-v8a"
  min_sdk: 32
  compile_sdk: 35
  target_sdk: 35
  page_size_kb: 16
spatial:
  sdk: "com.pico.spatial:bom:6.3.4"
  icon_spec: "PXRC-Package-R1001"
  experimental_api: true
  containers:
    - id: "MainPlanarWindow"
      form: planar
"""

SETTINGS_KTS = """\
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://artifact.bytedance.com/repository/Volcengine") }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://artifact.bytedance.com/repository/Volcengine") }
    }
}
rootProject.name = "FixtureApp"
include(":app")
"""

ROOT_BUILD_KTS = """\
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
}
"""

APP_BUILD_KTS = """\
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.fixtureapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.fixtureapp"
        minSdk = 32
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        ndk { abiFilters.add("arm64-v8a") }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    implementation(platform(libs.spatial.bom))
}
"""

CATALOG_TOML = """\
[versions]
agp = "8.13.2"
kotlin = "2.1.20"
spatialBom = "6.3.4"

[libraries]
spatial-bom = { group = "com.pico.spatial", name = "bom", version.ref = "spatialBom" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
"""

WRAPPER_PROPS = """\
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\\://services.gradle.org/distributions/gradle-8.13-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
"""

GITIGNORE = """\
build/
.gradle/
local.properties
*.keystore
*.jks
__pycache__/
"""


def write_valid_fixture(root: Path) -> Path:
    """在 root 下生成一个应全部通过（除可选 WARN）的最小合法仓库。"""
    (root / "app").mkdir(parents=True)
    (root / "gradle" / "wrapper").mkdir(parents=True)
    (root / "gradle").mkdir(exist_ok=True)
    (root / "store").mkdir(parents=True)

    (root / "settings.gradle.kts").write_text(SETTINGS_KTS, encoding="utf-8")
    (root / "build.gradle.kts").write_text(ROOT_BUILD_KTS, encoding="utf-8")
    (root / "gradle.properties").write_text(
        "org.gradle.jvmargs=-Xmx2048m\nandroid.useAndroidX=true\n", encoding="utf-8")
    (root / "gradle" / "libs.versions.toml").write_text(CATALOG_TOML, encoding="utf-8")
    (root / "gradle" / "wrapper" / "gradle-wrapper.properties").write_text(WRAPPER_PROPS, encoding="utf-8")
    (root / "gradle" / "wrapper" / "gradle-wrapper.jar").write_bytes(b"PK\x03\x04dummy-wrapper-jar")
    gradlew = root / "gradlew"
    gradlew.write_text("#!/bin/sh\nexit 0\n", encoding="utf-8")
    gradlew.chmod(0o755)
    (root / "gradlew.bat").write_text("@echo off\r\nexit /b 0\r\n", encoding="utf-8")
    (root / ".gitignore").write_text(GITIGNORE, encoding="utf-8")
    (root / "app" / "build.gradle.kts").write_text(APP_BUILD_KTS, encoding="utf-8")
    (root / "vibelab.yaml").write_text(VALID_YAML, encoding="utf-8")

    (root / "store" / "icon-1024.png").write_bytes(make_png(1024, 1024))
    (root / "store" / "poster-2560x1440.jpg").write_bytes(make_jpeg(2560, 1440))
    (root / "store" / "detail-1.jpg").write_bytes(make_jpeg(2560, 1440))
    return root


def statuses(rep: vc.Report, fid: str) -> list[vc.Finding]:
    return [f for f in rep.findings if f.id == fid]


def messages(rep: vc.Report, fid: str, status: str | None = None) -> list[str]:
    out = []
    for f in rep.findings:
        if f.id == fid and (status is None or f.status == status):
            out.append(f.message)
    return out


class FixtureTestCase(unittest.TestCase):
    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory(prefix="vibelab-check-test-")
        self.root = Path(self._tmp.name) / "repo"
        self.root.mkdir()
        write_valid_fixture(self.root)

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def run_check(self, apk: Path | None = None) -> vc.Report:
        return vc.run_checks(self.root, apk)

    def test_valid_fixture_has_no_fail(self) -> None:
        rep = self.run_check()
        fails = [f for f in rep.findings if f.status == "FAIL"]
        self.assertEqual(fails, [], msg="\n".join(f"[{f.id}] {f.message}" for f in fails))
        self.assertEqual(rep.counts()["FAIL"], 0)
        # 关键检查项都应出现 PASS
        for fid in ("repo_shape", "forbidden", "wrapper", "agp", "sdk", "abi",
                    "legacy_packaging", "package_name", "manifest", "media",
                    "placeholder", "ai_fields"):
            self.assertTrue(any(f.id == fid and f.status == "PASS" for f in rep.findings),
                            msg=f"缺少 {fid} 的 PASS 结论")

    def test_json_cli_main(self) -> None:
        buf = io.StringIO()
        with redirect_stdout(buf):
            rc = vc.main([str(self.root), "--json"])
        self.assertEqual(rc, 0)
        payload = json.loads(buf.getvalue())
        self.assertEqual(payload["verdict"], "pass")
        self.assertEqual(payload["summary"]["FAIL"], 0)
        self.assertIn("findings", payload)

    def _write_fake_apk_at_yaml_path(self) -> Path:
        apk_dir = self.root / "app" / "build" / "outputs" / "apk" / "release"
        apk_dir.mkdir(parents=True, exist_ok=True)
        apk = apk_dir / "app-release-unsigned.apk"
        with zipfile.ZipFile(apk, "w") as zf:
            zf.writestr("lib/arm64-v8a/libgood.so", make_elf64(0x4000))
        return apk

    def test_bare_check_auto_detects_built_apk(self) -> None:
        # 构建后即使不传 --apk，默认命令也应自动探测 vibelab.yaml build.apk_path
        apk = self._write_fake_apk_at_yaml_path()
        with mock.patch.object(vc, "find_zipalign", return_value=None):
            rep = self.run_check()
        self.assertIsNotNone(rep.apk)
        self.assertEqual(rep.apk, apk.resolve())
        native = [f for f in rep.findings if f.id == "apk_native_align"]
        self.assertEqual(len(native), 1)
        self.assertEqual(native[0].status, "PASS", msg=native[0].message)
        self.assertFalse(rep.has_fail, msg="\n".join(
            f"[{f.id}] {f.status} {f.message}"
            for f in rep.findings if f.status == "FAIL"))

    def test_cli_bare_json_reports_auto_detected_apk(self) -> None:
        apk = self._write_fake_apk_at_yaml_path()
        buf = io.StringIO()
        with mock.patch.object(vc, "find_zipalign", return_value=None):
            with redirect_stdout(buf):
                rc = vc.main([str(self.root), "--json"])
        self.assertEqual(rc, 0)
        payload = json.loads(buf.getvalue())
        self.assertEqual(payload["verdict"], "pass")
        self.assertIsNotNone(payload["apk"])
        self.assertEqual(Path(payload["apk"]), apk.resolve())

    def test_subprocess_runs_under_python_isolated_mode(self) -> None:
        """以 python3 -I 子进程运行，证明仅依赖标准库且隔离模式可用。"""
        checker = TOOLS_DIR / "vibelab_check.py"
        proc = subprocess.run(
            [sys.executable, "-I", str(checker), str(self.root), "--json"],
            capture_output=True, text=True, timeout=120,
        )
        self.assertEqual(proc.returncode, 0, msg=proc.stderr)
        payload = json.loads(proc.stdout)
        self.assertEqual(payload["verdict"], "pass")

    def test_missing_path_returns_2(self) -> None:
        rc = vc.main([str(Path(self._tmp.name) / "does-not-exist")])
        self.assertEqual(rc, 2)

    def test_maven_local_is_fail(self) -> None:
        app_build = self.root / "app" / "build.gradle.kts"
        app_build.write_text(app_build.read_text(encoding="utf-8") + "\nmavenLocal()\n",
                             encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("mavenLocal" in m for m in messages(rep, "forbidden", "FAIL")))
        self.assertTrue(rep.has_fail)

    def test_keystore_file_is_fail(self) -> None:
        (self.root / "app" / "release.jks").write_bytes(b"fake-keystore")
        rep = self.run_check()
        self.assertTrue(any("release.jks" in m for m in messages(rep, "forbidden", "FAIL")))

    def test_storefile_in_gradle_is_fail(self) -> None:
        app_build = self.root / "app" / "build.gradle.kts"
        app_build.write_text(
            app_build.read_text(encoding="utf-8")
            + '\nsigningConfigs { release { storeFile = file("release.jks") } }\n',
            encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("storeFile" in m or "keystore" in m.lower()
                            for m in messages(rep, "forbidden", "FAIL")))

    def test_node_step_in_gradle_is_fail(self) -> None:
        app_build = self.root / "app" / "build.gradle.kts"
        app_build.write_text(
            app_build.read_text(encoding="utf-8")
            + '\ntasks.register("buildWeb", Exec) { commandLine "node", "build.js" }\n',
            encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("Node" in m or "node" in m for m in messages(rep, "forbidden", "FAIL")))

    def test_org_gradle_java_home_is_fail(self) -> None:
        gp = self.root / "gradle.properties"
        gp.write_text(gp.read_text(encoding="utf-8") + "org.gradle.java.home=/opt/jdk17\n",
                      encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("org.gradle.java.home" in m for m in messages(rep, "forbidden", "FAIL")))

    def test_local_properties_untracked_warn_then_tracked_fail(self) -> None:
        lp = self.root / "local.properties"
        lp.write_text("sdk.dir=/Users/tester/Library/Android/sdk\n", encoding="utf-8")
        rep = self.run_check()
        warns = messages(rep, "forbidden", "WARN")
        self.assertTrue(any("local.properties" in m for m in warns), msg=str(warns))
        self.assertFalse(any("local.properties" in m for m in messages(rep, "forbidden", "FAIL")))

        # git init + 暂存即进入索引，`git ls-files` 会视为已跟踪（无需 commit，
        # 也避免触发本机全局 git 身份守卫）。
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True, timeout=30)
        # 夹具 .gitignore 已忽略 local.properties；用 -f 模拟“仍被纳入版本控制”的违规状态。
        subprocess.run(["git", "add", "-f", "local.properties"], cwd=self.root, check=True, timeout=30)

        rep2 = self.run_check()
        self.assertTrue(any("local.properties" in m for m in messages(rep2, "forbidden", "FAIL")))

    def test_unconditional_release_debug_signing_warns(self) -> None:
        app_build = self.root / "app" / "build.gradle.kts"
        text = app_build.read_text(encoding="utf-8")
        text = text.replace(
            "        release {\n            isMinifyEnabled = false\n        }",
            "        release {\n            isMinifyEnabled = false\n"
            "            signingConfig = signingConfigs.getByName(\"debug\")\n        }",
        )
        app_build.write_text(text, encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("signingConfig" in m for m in messages(rep, "forbidden", "WARN")))

    def test_wrapper_version_wrong_is_fail(self) -> None:
        props = self.root / "gradle" / "wrapper" / "gradle-wrapper.properties"
        props.write_text(WRAPPER_PROPS.replace("gradle-8.13-bin.zip", "gradle-8.10.2-bin.zip"),
                         encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("8.10.2" in m for m in messages(rep, "wrapper", "FAIL")))

    def test_agp_version_wrong_is_fail(self) -> None:
        cat = self.root / "gradle" / "libs.versions.toml"
        cat.write_text(cat.read_text(encoding="utf-8").replace('agp = "8.13.2"', 'agp = "8.7.3"'),
                       encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("8.7.3" in m for m in messages(rep, "agp", "FAIL")))

    def test_sdk_out_of_range_is_fail(self) -> None:
        app_build = self.root / "app" / "build.gradle.kts"
        text = app_build.read_text(encoding="utf-8").replace("compileSdk = 35", "compileSdk = 34")
        app_build.write_text(text, encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("compileSdk=34" in m for m in messages(rep, "sdk", "FAIL")))

    def test_legacy_packaging_true_is_fail(self) -> None:
        app_build = self.root / "app" / "build.gradle.kts"
        app_build.write_text(
            app_build.read_text(encoding="utf-8").replace(
                "useLegacyPackaging = false", "useLegacyPackaging = true"),
            encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("useLegacyPackaging" in m for m in messages(rep, "legacy_packaging", "FAIL")))

    def test_extra_abi_is_fail(self) -> None:
        app_build = self.root / "app" / "build.gradle.kts"
        app_build.write_text(
            app_build.read_text(encoding="utf-8").replace(
                'abiFilters.add("arm64-v8a")',
                'abiFilters.add("arm64-v8a"); abiFilters.add("armeabi-v7a")'),
            encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("armeabi-v7a" in m for m in messages(rep, "abi", "FAIL")))

    def test_two_application_modules_is_fail(self) -> None:
        (self.root / "feature" ).mkdir()
        (self.root / "feature" / "build.gradle.kts").write_text(APP_BUILD_KTS, encoding="utf-8")
        settings = self.root / "settings.gradle.kts"
        settings.write_text(
            settings.read_text(encoding="utf-8").replace('include(":app")', 'include(":app")\ninclude(":feature")'),
            encoding="utf-8")
        rep = self.run_check()
        self.assertTrue(any("2 个 com.android.application" in m for m in messages(rep, "repo_shape", "FAIL")))

    def test_bad_manifest_enums_and_limits(self) -> None:
        bad_yaml = """\
app:
  name: "{long_name}"
  slogan: "ok"
  description: "short"
  tags:
    - vibelab_server_vibe_app_tag_unknown_xyz
    - vibelab_server_vibe_app_tag_utility
  category: Games
  icon: store/icon-1024.png
  landscape: store/poster-2560x1440.jpg
  detail_images:
    - store/detail-1.jpg
version:
  name: "1.0.0"
  notes: "n"
build:
  repo_url: https://gitlab.com/example/fixture
  repo_visibility: secret
  tech_stack: android_spatial
  ai_tool: Claude Code
  ai_model: m1
  features:
    - microphone
    - controller_support
  teammates:
    - "a-very-long-teammate-name-over-twenty-chars"
"""
        long_name = "x" * 60
        bad_yaml = bad_yaml.replace('"{long_name}"', f'"{long_name}"')
        (self.root / "vibelab.yaml").write_text(bad_yaml, encoding="utf-8")
        rep = self.run_check()
        manifest_fail_msgs = "\n".join(messages(rep, "manifest", "FAIL"))
        for expected in ("超过上限 50", "非官方预设键", "去重后有 2 个键", "category='Games'",
                         "gitlab.com", "repo_visibility='secret'", "非法枚举 'microphone'",
                         "超过 CLI 上限 20"):
            self.assertIn(expected, manifest_fail_msgs, msg=f"未找到 {expected}\n{manifest_fail_msgs}")
        self.assertTrue(rep.has_fail)

    def test_placeholder_ai_warn_but_pass(self) -> None:
        yaml_text = VALID_YAML.replace(
            'ai_model: "fixture-test-model-1"',
            'ai_model: "TODO_REPLACE_WITH_YOUR_REAL_MODEL"',
        ).replace(
            '  notes: |\n    Initial fixture release notes.',
            '  notes: |\n    Initial fixture release notes.\n    TODO(创作者): 替换为真实更新说明。',
        )
        (self.root / "vibelab.yaml").write_text(yaml_text, encoding="utf-8")
        rep = self.run_check()
        self.assertFalse(rep.has_fail, msg="\n".join(
            f"[{f.id}] {f.message}" for f in rep.findings if f.status == "FAIL"))
        self.assertTrue(any("TODO_REPLACE" in m for m in messages(rep, "ai_fields", "WARN")))
        self.assertTrue(any("version.notes" in m for m in messages(rep, "placeholder", "WARN")))

    def test_missing_manifest_is_fail(self) -> None:
        (self.root / "vibelab.yaml").unlink()
        rep = self.run_check()
        self.assertTrue(any("未找到 vibelab.yaml" in m for m in messages(rep, "manifest", "FAIL")))

    def test_media_wrong_dimensions_is_fail(self) -> None:
        # 用 1920x1080 PNG 覆盖声称 2560x1440 的 JPG 路径
        (self.root / "store" / "poster-2560x1440.jpg").write_bytes(make_png(1920, 1080))
        rep = self.run_check()
        media_fails = "\n".join(messages(rep, "media", "FAIL"))
        self.assertIn("1920x1080", media_fails)
        self.assertIn("2560x1440", media_fails)

    def test_media_missing_file_is_fail(self) -> None:
        (self.root / "store" / "detail-1.jpg").unlink()
        rep = self.run_check()
        media_fails = "\n".join(messages(rep, "media", "FAIL"))
        self.assertIn("detail-1.jpg", media_fails)
        self.assertIn("文件不存在", media_fails)

    def test_rules_json_is_loaded(self) -> None:
        rules = vc.load_rules(TOOLS_DIR, self.root)
        self.assertEqual(rules.get("schema_version"), "1.0.0")
        keys = [t["key"] for t in rules["enums"]["tags_preset_keys"]]
        self.assertIn("vibelab_server_vibe_app_tag_utility", keys)
        self.assertIn("controller_support", [f["key"] for f in rules["enums"]["features"]])


class ImageHeaderTests(unittest.TestCase):
    def test_synthetic_png_dimensions(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            p = Path(tmp) / "a.png"
            p.write_bytes(make_png(1024, 1024))
            info = vc.read_image_header(p)
            self.assertEqual(info, {"format": "png", "width": 1024, "height": 1024})
            p2 = Path(tmp) / "b.png"
            p2.write_bytes(make_png(2560, 1440))
            self.assertEqual(vc.read_image_header(p2)["width"], 2560)

    def test_synthetic_jpeg_dimensions(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            p = Path(tmp) / "a.jpg"
            p.write_bytes(make_jpeg(2560, 1440))
            info = vc.read_image_header(p)
            self.assertEqual(info, {"format": "jpeg", "width": 2560, "height": 1440})
            p2 = Path(tmp) / "b.jpg"
            p2.write_bytes(make_jpeg(1024, 1024))
            self.assertEqual(vc.read_image_header(p2), {"format": "jpeg", "width": 1024, "height": 1024})

    @unittest.skipUnless((STARTER_ROOT / "store" / "icon-1024.jpg").is_file(),
                         "starter store media not present")
    def test_real_starter_media_headers(self) -> None:
        if not (STARTER_ROOT / "store" / "poster-2560x1440.jpg").is_file():
            self.skipTest("starter store media bundle not present in this product repo")
        self.assertEqual(vc.read_image_header(STARTER_ROOT / "store" / "icon-1024.jpg"),
                         {"format": "jpeg", "width": 1024, "height": 1024})
        self.assertEqual(vc.read_image_header(STARTER_ROOT / "store" / "poster-2560x1440.jpg"),
                         {"format": "jpeg", "width": 2560, "height": 1440})
        self.assertEqual(vc.read_image_header(STARTER_ROOT / "store" / "detail-1.jpg"),
                         {"format": "jpeg", "width": 2560, "height": 1440})
        self.assertEqual(vc.read_image_header(STARTER_ROOT / "store" / "square-poster-1024.jpg"),
                         {"format": "jpeg", "width": 1024, "height": 1024})


class YamlParserTests(unittest.TestCase):
    def test_subset_features(self) -> None:
        text = """\
# 顶层注释
app:
  name: "Hello: World"   # 行内注释
  count: 3
  ok: true
  nothing: null
  tags:
    - alpha
    - beta
  flow: [a, b, "c,d"]
  block: |
    line one
    line two
  folded: >-
    wrapped
    words
    - item
  nested:
    - id: "A"
      form: planar
    - id: B
      form: stage
"""
        d = vc.yaml_loads(text)
        self.assertEqual(d["app"]["name"], "Hello: World")
        self.assertEqual(d["app"]["count"], 3)
        self.assertIs(d["app"]["ok"], True)
        self.assertIsNone(d["app"]["nothing"])
        self.assertEqual(d["app"]["tags"], ["alpha", "beta"])
        self.assertEqual(d["app"]["flow"], ["a", "b", "c,d"])
        self.assertEqual(d["app"]["block"], "line one\nline two\n")
        self.assertEqual(d["app"]["folded"], "wrapped words - item")
        self.assertEqual(d["app"]["nested"][0], {"id": "A", "form": "planar"})
        self.assertEqual(d["app"]["nested"][1], {"id": "B", "form": "stage"})

    def test_real_starter_manifest_parses(self) -> None:
        p = STARTER_ROOT / "vibelab.yaml"
        if not p.is_file():
            self.skipTest("starter vibelab.yaml not present")
        starter_text = p.read_text(encoding="utf-8")
        # In a product repository (e.g. slidespace-xr) the vendored checker
        # self-test keeps the upstream Hello Space template assertions only
        # when this repo IS the vibelab-starter template; product manifests are
        # validated by running tools/vibelab_check.py directly.
        if "Hello Space" not in starter_text:
            self.skipTest(
                "STARTER_ROOT (%s) is not the vibelab-starter Hello Space template"
                % STARTER_ROOT
            )
        d = vc.yaml_loads(starter_text)
        self.assertEqual(d["app"]["name"], "Hello Space")
        self.assertEqual(d["app"]["tags"], ["vibelab_server_vibe_app_tag_utility"])
        self.assertEqual(d["build"]["features"], ["controller_support"])
        self.assertTrue(d["app"]["description"].startswith("【PICO Space Program 参赛作品】"))
        self.assertIn("TODO_REPLACE", d["build"]["ai_model"])
        self.assertEqual(d["spatial"]["containers"][0]["id"], "MainPlanarWindow")


class ElfAndApkTests(unittest.TestCase):
    def test_elf_alignment_parser(self) -> None:
        self.assertEqual(vc.elf_load_alignments(make_elf64(0x1000)), [0x1000])
        self.assertEqual(vc.elf_load_alignments(make_elf64(0x4000)), [0x4000])
        self.assertIsNone(vc.elf_load_alignments(b"not an elf file at all"))

    def _fake_apk(self, tmp: Path, libs: dict[str, bytes]) -> Path:
        apk = tmp / "fake.apk"
        with zipfile.ZipFile(apk, "w") as zf:
            for name, data in libs.items():
                zf.writestr(name, data)
        return apk

    def test_apk_native_alignment_detects_bad_align(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            apk = self._fake_apk(tmp_path, {
                "lib/arm64-v8a/libbad.so": make_elf64(0x1000),
                "lib/arm64-v8a/libgood.so": make_elf64(0x4000),
            })
            rules = vc.load_rules(TOOLS_DIR, tmp_path)
            rep = vc.Report(tmp_path, rules, apk)
            with mock.patch.object(vc, "find_zipalign", return_value=None):
                vc.check_apk(rep)
            native = [f for f in rep.findings if f.id == "apk_native_align"]
            self.assertEqual(len(native), 1)
            self.assertEqual(native[0].status, "FAIL")
            self.assertIn("libbad.so", native[0].message)
            self.assertIn("0x1000", native[0].message)
            size = [f for f in rep.findings if f.id == "apk_size"][0]
            self.assertEqual(size.status, "PASS")

    def test_apk_native_alignment_passes_good(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            apk = self._fake_apk(tmp_path, {
                "lib/arm64-v8a/libgood.so": make_elf64(0x4000),
            })
            rules = vc.load_rules(TOOLS_DIR, tmp_path)
            rep = vc.Report(tmp_path, rules, apk)
            with mock.patch.object(vc, "find_zipalign", return_value=None):
                vc.check_apk(rep)
            native = [f for f in rep.findings if f.id == "apk_native_align"][0]
            self.assertEqual(native.status, "PASS", msg=native.message)
            self.assertIn("0x4000", native.message)

    def test_apk_extra_abi_detected(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            apk = self._fake_apk(tmp_path, {
                "lib/arm64-v8a/libx.so": make_elf64(0x4000),
                "lib/armeabi-v7a/liby.so": make_elf64(0x4000, machine=40),
            })
            rules = vc.load_rules(TOOLS_DIR, tmp_path)
            rep = vc.Report(tmp_path, rules, apk)
            with mock.patch.object(vc, "find_zipalign", return_value=None):
                vc.check_apk(rep)
            native = [f for f in rep.findings if f.id == "apk_native_align"][0]
            self.assertEqual(native.status, "FAIL")
            self.assertIn("armeabi-v7a", native.message)

    @unittest.skipUnless(
        (STARTER_ROOT / "app" / "build" / "outputs" / "apk" / "release" / "app-release-unsigned.apk").is_file(),
        "starter release APK not built")
    def test_real_starter_apk_passes_alignment(self) -> None:
        apk = STARTER_ROOT / "app" / "build" / "outputs" / "apk" / "release" / "app-release-unsigned.apk"
        rules = vc.load_rules(TOOLS_DIR, STARTER_ROOT)
        rep = vc.Report(STARTER_ROOT, rules, apk)
        vc.check_apk(rep)
        za = [f for f in rep.findings if f.id == "apk_zipalign"][0]
        na = [f for f in rep.findings if f.id == "apk_native_align"][0]
        sz = [f for f in rep.findings if f.id == "apk_size"][0]
        self.assertEqual(za.status, "PASS", msg=za.message + za.hint)
        self.assertEqual(na.status, "PASS", msg=na.message + na.hint)
        self.assertEqual(sz.status, "PASS", msg=sz.message)


class AutoDetectApkTests(unittest.TestCase):
    def test_prefers_yaml_apk_path(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            apk = root / "custom" / "out.apk"
            apk.parent.mkdir(parents=True)
            apk.write_bytes(b"PK\x03\x04")
            data = {"build": {"apk_path": "custom/out.apk"}}
            self.assertEqual(vc.auto_detect_apk(root, data), apk.resolve())

    def test_falls_back_to_standard_release_unsigned(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            apk = root / "app" / "build" / "outputs" / "apk" / "release" / "app-release-unsigned.apk"
            apk.parent.mkdir(parents=True)
            apk.write_bytes(b"PK\x03\x04")
            self.assertEqual(vc.auto_detect_apk(root, {}), apk.resolve())

    def test_missing_yaml_path_falls_back_to_debug_glob(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            apk = root / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"
            apk.parent.mkdir(parents=True)
            apk.write_bytes(b"PK\x03\x04")
            data = {"build": {"apk_path":
                              "app/build/outputs/apk/release/app-release-unsigned.apk"}}
            self.assertEqual(vc.auto_detect_apk(root, data), apk.resolve())

    def test_returns_none_when_no_apk(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.assertIsNone(vc.auto_detect_apk(root, None))
            self.assertIsNone(vc.auto_detect_apk(root, {}))
            self.assertIsNone(vc.auto_detect_apk(root, {"build": {}}))
            self.assertIsNone(vc.auto_detect_apk(root, {"build": {"apk_path": "nope.apk"}}))


class ApkStalenessTests(unittest.TestCase):
    """apk_stale：1.2.3 起只按最新构建输入文件 mtime（2 秒容差）判定；

    最新触及构建输入的提交时间仍收集并展示，但仅作信息、不参与判定。
    """

    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory(prefix="vibelab-stale-test-")
        self.root = Path(self._tmp.name) / "repo"
        self.root.mkdir()
        write_valid_fixture(self.root)
        self.apk_dir = self.root / "app" / "build" / "outputs" / "apk" / "release"
        self.apk_dir.mkdir(parents=True, exist_ok=True)
        self.apk = self.apk_dir / "app-release-unsigned.apk"
        with zipfile.ZipFile(self.apk, "w") as zf:
            zf.writestr("lib/arm64-v8a/libgood.so", make_elf64(0x4000))

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def _run_check(self) -> vc.Report:
        with mock.patch.object(vc, "find_zipalign", return_value=None):
            return vc.run_checks(self.root)

    def _staleness(self, rep: vc.Report) -> list[vc.Finding]:
        return [f for f in rep.findings if f.id == "apk_stale"]

    def _set_build_input_times(self, ts: float) -> None:
        """把 STALENESS_BUILD_INPUT_PATHS 展开后存在的文件 mtime 设为 ts。

        目录递归时由检查器同一套 SKIP_DIRS 规则跳过 build/ 等产物目录，
        因此不会动到 app/build 下的夹具 APK。
        """
        for rel in vc._expand_input_paths(self.root, vc.STALENESS_BUILD_INPUT_PATHS):
            target = self.root / rel
            if target.is_file():
                os.utime(target, (ts, ts))
            elif target.is_dir():
                for dirpath, dirnames, filenames in os.walk(target):
                    dirnames[:] = [d for d in dirnames if d not in vc.SKIP_DIRS]
                    for name in filenames:
                        fp = Path(dirpath) / name
                        os.utime(fp, (ts, ts))

    def _git(self, *args: str, env: dict | None = None) -> subprocess.CompletedProcess:
        return subprocess.run(
            ["git", "-C", str(self.root), *args],
            capture_output=True, text=True, timeout=30, env=env,
        )

    def _git_commit(self, message: str, date_iso: str | None = None) -> None:
        """在临时仓提交；固定提交日期用于确定性断言。

        不覆盖身份：本机有全局 Git 身份守卫；CI 临时仓若无身份则跳过用例。
        """
        env = dict(os.environ)
        if date_iso is not None:
            env["GIT_AUTHOR_DATE"] = date_iso
            env["GIT_COMMITTER_DATE"] = date_iso
        self._git("add", "-A")
        proc = self._git("commit", "-q", "-m", message, env=env)
        if proc.returncode != 0:
            self.skipTest(f"临时 git 仓无法提交（环境无可用 git 身份）：{proc.stderr.strip()}")

    def _git_head_ct(self) -> int:
        return int(self._git("log", "-1", "--format=%ct").stdout.strip())

    def _git_input_commit(self) -> tuple[int, str]:
        """最新触及构建输入路径的提交 (committer epoch, '短SHA 主题')。"""
        proc = self._git(
            "log", "-1", "--format=%ct%x09%h%x09%s", "--",
            "app", "build.gradle.kts", "build.gradle",
            "settings.gradle.kts", "settings.gradle",
            "gradle.properties", "gradle",
        )
        token = proc.stdout.strip()
        ts_text, _, meta = token.partition("\t")
        return int(ts_text), meta

    def test_fresh_apk_reports_pass(self) -> None:
        # 构建输入先落盘（旧），APK 刚构建（新）-> apk_stale PASS。
        now = time.time()
        self._set_build_input_times(now - 1000)
        os.utime(self.apk, (now, now))
        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        self.assertEqual(findings[0].status, "PASS", msg=findings[0].message)
        self.assertIn("同步", findings[0].message)
        self.assertFalse(any(f.status == "WARN" for f in findings))

    def test_stale_apk_reports_warn_with_times_and_rebuild_command(self) -> None:
        # APK 比所有构建输入旧 1 小时以上 -> WARN，含本地时间戳、点名最新
        # 构建输入文件，并给出重建命令。
        now = time.time()
        self._set_build_input_times(now - 1000)
        old_apk = now - 5000
        os.utime(self.apk, (old_apk, old_apk))
        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        finding = findings[0]
        self.assertEqual(finding.status, "WARN", msg=finding.message)
        self.assertFalse(rep.has_fail)
        self.assertEqual(rep.counts()["FAIL"], 0)
        # 两个本地时间戳（YYYY-MM-DD HH:MM:SS）都出现在消息里
        self.assertIn("APK 时间：", finding.message)
        self.assertIn("最新构建输入文件：", finding.message)
        self.assertRegex(finding.message, r"APK 时间：\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}")
        self.assertRegex(
            finding.message,
            r"最新构建输入文件：[^，\n]+，修改时间 \d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}",
        )
        self.assertIn("本地时间", finding.message)
        # 修复建议给出模板文档的 release 构建命令
        self.assertIn("./gradlew assembleRelease", finding.hint)
        self.assertIn("app-release-unsigned.apk", finding.hint)

    def test_missing_git_falls_back_to_filesystem_mtimes(self) -> None:
        # 夹具目录不是 git 仓：时间收集必须回退到构建输入路径的文件系统 mtime。
        fresh = vc.collect_build_input_freshness(self.root, vc.STALENESS_BUILD_INPUT_PATHS)
        self.assertIsNotNone(fresh.file_ts)
        self.assertEqual(fresh.file_source, "filesystem walk")
        self.assertIsNone(fresh.commit_ts)

        # 把构建输入 gradle/libs.versions.toml 改成未来时间，APK 保持当前时间
        # -> 仅靠文件系统也能判 stale，且 WARN 点名该构建输入文件。
        future = time.time() + 3600
        catalog = self.root / "gradle" / "libs.versions.toml"
        os.utime(catalog, (future, future))
        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        self.assertEqual(findings[0].status, "WARN", msg=findings[0].message)
        self.assertIn("gradle/libs.versions.toml", findings[0].message)
        self.assertIn("文件系统遍历 mtime", findings[0].message)

    def test_docs_only_commit_after_apk_passes(self) -> None:
        # 场景 (a)：APK 构建之后只有 docs/ 与根 README 的文档提交，HEAD 提交
        # 时间比 APK 新，但没有任何构建输入变化 -> apk_stale 必须 PASS。
        now = time.time()
        old_input = now - 100_000
        apk_ts = now - 1_000
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        self._git("init", "-q")
        self._git_commit("initial fixture with build inputs", "2020-01-01T00:00:00 +0800")
        # 提交不重写工作区文件；再固定一次输入 mtime，并确保 APK 时间最晚设定。
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        (self.root / "docs").mkdir(exist_ok=True)
        (self.root / "docs" / "release-notes.md").write_text("# Release notes\n", encoding="utf-8")
        (self.root / "README.md").write_text("# Fixture README\n", encoding="utf-8")
        # 文档提交时间取当前时间（晚于 APK 的 apk_ts），复现旧逻辑的误报条件。
        self._git_commit("docs: refresh readiness facts")

        head_ct = self._git_head_ct()
        input_ct, input_meta = self._git_input_commit()
        self.assertGreater(head_ct, apk_ts, msg="前置条件：HEAD 时间应晚于 APK")
        self.assertLess(input_ct, apk_ts, msg="前置条件：构建输入提交应早于 APK")
        self.assertIn("initial fixture", input_meta)

        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        self.assertEqual(findings[0].status, "PASS", msg=findings[0].message)
        self.assertIn("同步", findings[0].message)
        # 被排除的文档路径不得出现在时效结论里。
        self.assertNotIn("docs/release-notes.md", findings[0].message)

    def test_app_source_modified_after_apk_warns_naming_file(self) -> None:
        # 场景 (b)：APK 之后 app 模块源码被修改 -> WARN，且消息点名最新的
        # 构建输入文件（相对路径）与其本地时间。
        now = time.time()
        self._set_build_input_times(now - 10_000)
        apk_ts = now - 5_000
        os.utime(self.apk, (apk_ts, apk_ts))

        src_dir = (
            self.root / "app" / "src" / "main" / "kotlin"
            / "com" / "example" / "fixtureapp"
        )
        src_dir.mkdir(parents=True, exist_ok=True)
        src_file = src_dir / "StaleScreen.kt"
        src_file.write_text(
            "package com.example.fixtureapp\n\nclass StaleScreen\n", encoding="utf-8")
        src_ts = now - 100
        os.utime(src_file, (src_ts, src_ts))

        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        finding = findings[0]
        self.assertEqual(finding.status, "WARN", msg=finding.message)
        rel = src_file.relative_to(self.root).as_posix()
        self.assertIn(rel, finding.message)
        self.assertIn(vc.format_local_time(src_ts), finding.message)
        expected_time_pattern = (
            r"最新构建输入文件：" + re.escape(rel)
            + r"，修改时间 \d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}"
        )
        self.assertRegex(finding.message, expected_time_pattern)
        self.assertIn("./gradlew assembleRelease", finding.hint)

    def test_rebase_like_head_time_newer_but_inputs_unchanged_passes(self) -> None:
        # 场景 (c)：rebase 改写了顶端提交的 committer 时间（固定 2030 年），
        # plain HEAD 比 APK 新；但该提交只动文档，最新触及构建输入的提交仍是
        # 2020 年那次 -> 新逻辑只看构建输入信号，apk_stale 必须 PASS。
        now = time.time()
        old_input = now - 100_000
        apk_ts = now - 1_000
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        self._git("init", "-q")
        self._git_commit("initial fixture with build inputs", "2020-01-01T00:00:00 +0800")
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        (self.root / "docs").mkdir(exist_ok=True)
        (self.root / "docs" / "rebase-notes.md").write_text("# Rebase notes\n", encoding="utf-8")
        # 模拟 rebase 后被重写的 committer 日期（未来时间），文件内容相对
        # 构建输入没有任何变化。
        self._git_commit("docs: notes after rebase", "2030-01-01T00:00:00 +0800")

        head_ct = self._git_head_ct()
        input_ct, input_meta = self._git_input_commit()
        self.assertGreater(head_ct, apk_ts, msg="前置条件：被改写的 HEAD 时间应晚于 APK")
        self.assertLess(input_ct, apk_ts, msg="前置条件：构建输入提交应早于 APK")
        self.assertIn("initial fixture", input_meta)

        fresh = vc.collect_build_input_freshness(
            self.root, vc.STALENESS_BUILD_INPUT_PATHS)
        self.assertIsNotNone(fresh.commit_ts)
        self.assertLess(fresh.commit_ts, apk_ts)
        self.assertIn("initial fixture", fresh.commit_label)

        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        self.assertEqual(findings[0].status, "PASS", msg=findings[0].message)
        self.assertIn("同步", findings[0].message)

    def test_build_then_commit_commit_newer_but_file_mtimes_older_passes(self) -> None:
        # 1.2.3 核心回归（spatialfiles-xr 5564cc5）：正常工作流「先构建 APK，
        # 再提交」——APK 构建于 08:10:07，最新构建输入文件 mtime 08:09:10
        # （早于 APK，APK 当前），但触及构建输入的提交在 08:11:23（晚于 APK）。
        # 旧逻辑把提交时间当作判定信号而误报 WARN；1.2.3 只看文件 mtime，必须
        # PASS，且提交仍出现在消息中并明确标注不参与判定。
        now = time.time()
        old_input = now - 100_000
        apk_ts = now - 1_000
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        self._git("init", "-q")
        # 提交使用当前 committer 时间（晚于固定的 apk_ts 约 1000 秒），且该提交
        # 触及 app/ 与根构建脚本等全部构建输入，复现「构建后提交」。
        self._git_commit("feat(app): build apk then commit sources")

        head_ct = self._git_head_ct()
        input_ct, input_meta = self._git_input_commit()
        self.assertGreater(head_ct, apk_ts, msg="前置条件：HEAD 时间应晚于 APK")
        self.assertGreater(
            input_ct, apk_ts,
            msg="前置条件：触及构建输入的提交时间应晚于 APK（旧逻辑误报条件）",
        )
        self.assertIn("build apk then commit sources", input_meta)

        fresh = vc.collect_build_input_freshness(self.root)
        self.assertEqual(fresh.file_source, "git ls-files")
        self.assertIsNotNone(fresh.file_ts)
        self.assertLess(
            fresh.file_ts, apk_ts,
            msg=f"前置条件：最新构建输入文件 mtime 应早于 APK：{fresh.file_label}",
        )
        self.assertIsNotNone(fresh.commit_ts)
        self.assertGreater(fresh.commit_ts, apk_ts)
        # 容差常量与规则口径一致。
        self.assertEqual(vc.STALENESS_MTIME_TOLERANCE_SECONDS, 2.0)

        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        finding = findings[0]
        self.assertEqual(finding.status, "PASS", msg=finding.message)
        self.assertFalse(any(f.status == "WARN" for f in findings))
        self.assertIn("同步", finding.message)
        # 提交信号保留在消息里，但必须明确标注仅信息、不参与判定，并点名该提交。
        self.assertIn("最新构建输入提交（仅信息展示，不参与时效判定）", finding.message)
        self.assertIn("build apk then commit sources", finding.message)
        self.assertIn("不影响时效判定", finding.message)
        self.assertIn("先构建 APK 再提交", finding.message)
        # 判定依据点名最新构建输入文件及其时间。
        self.assertIn("最新构建输入文件", finding.message)

    def test_mtime_tolerance_absorbs_granularity_and_flags_real_change(self) -> None:
        # 2 秒容差：最新构建输入文件仅比 APK 新 1 秒（时间戳粒度/落盘误差）->
        # PASS；同一文件新 5 秒（超过容差）-> WARN 并点名版本目录。
        now = time.time()
        apk_ts = now - 10_000
        self._set_build_input_times(apk_ts - 1_000)
        os.utime(self.apk, (apk_ts, apk_ts))
        catalog = self.root / "gradle" / "libs.versions.toml"

        near_ts = apk_ts + 1.0
        os.utime(catalog, (near_ts, near_ts))
        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        self.assertEqual(findings[0].status, "PASS", msg=findings[0].message)
        self.assertIn("容差", findings[0].message)

        far_ts = apk_ts + 5.0
        os.utime(catalog, (far_ts, far_ts))
        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        finding = findings[0]
        self.assertEqual(finding.status, "WARN", msg=finding.message)
        self.assertIn("gradle/libs.versions.toml", finding.message)
        self.assertIn("容差", finding.message)
        self.assertIn("./gradlew assembleRelease", finding.hint)

    def test_version_catalog_changed_after_apk_warns(self) -> None:
        # 场景 (d)：gradle/libs.versions.toml（版本目录，构建输入）在 APK 之后
        # 修改并提交 -> WARN，且消息点名 gradle/libs.versions.toml 与其时间。
        now = time.time()
        self._set_build_input_times(now - 100_000)
        apk_ts = now - 1_000
        os.utime(self.apk, (apk_ts, apk_ts))

        self._git("init", "-q")
        self._git_commit("initial fixture with build inputs", "2020-01-01T00:00:00 +0800")
        self._set_build_input_times(now - 100_000)
        os.utime(self.apk, (apk_ts, apk_ts))

        catalog = self.root / "gradle" / "libs.versions.toml"
        catalog_text = catalog.read_text(encoding="utf-8")
        catalog.write_text(
            catalog_text.replace('agp = "8.13.2"', 'agp = "8.13.3"'),
            encoding="utf-8",
        )
        catalog_ts = time.time()
        os.utime(catalog, (catalog_ts, catalog_ts))
        self._git_commit("chore(gradle): bump AGP version catalog")

        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        finding = findings[0]
        self.assertEqual(finding.status, "WARN", msg=finding.message)
        self.assertIn("gradle/libs.versions.toml", finding.message)
        self.assertIn(vc.format_local_time(catalog_ts), finding.message)
        self.assertRegex(
            finding.message,
            r"最新构建输入文件：gradle/libs\.versions\.toml，修改时间 "
            r"\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}",
        )

    def test_test_exclude_specs_cover_test_sources_and_match(self) -> None:
        # 1.2.2：任务要求的四类测试源集与 Roborazzi/截图产物都在排除规格内，
        # git pathspec 与文件系统匹配器口径一致。
        for spec in (
            "app/src/test",
            "app/src/androidTest",
            "app/src/testDebug*",
            "app/src/testRelease*",
        ):
            self.assertIn(spec, vc.STALENESS_TEST_EXCLUDE_PATHS)
        git_specs = vc._git_exclude_pathspecs(vc.STALENESS_TEST_EXCLUDE_PATHS)
        self.assertTrue(all(spec.startswith(":(exclude)") for spec in git_specs))
        self.assertIn(":(exclude)app/src/test", git_specs)
        excludes = vc.STALENESS_TEST_EXCLUDE_PATHS
        self.assertTrue(vc._is_excluded_build_input(
            "app/src/test/kotlin/com/example/StoreScreenScreenshotTest.kt", excludes))
        self.assertTrue(vc._is_excluded_build_input(
            "app/src/androidTest/kotlin/com/example/InstrumentedTest.kt", excludes))
        self.assertTrue(vc._is_excluded_build_input(
            "app/src/testDebug/kotlin/com/example/DebugVariantTest.kt", excludes))
        self.assertTrue(vc._is_excluded_build_input(
            "app/src/testRelease/kotlin/com/example/ReleaseVariantTest.kt", excludes))
        self.assertTrue(vc._is_excluded_build_input(
            "app/src/test/roborazzi/screenshot/StoreScreen.png", excludes))
        self.assertTrue(vc._is_excluded_build_input("app/roborazzi/shot.png", excludes))
        # 主源码与 build/ 产物不被测试排除规格误伤（build/ 另由 SKIP_DIRS 跳过）。
        self.assertFalse(vc._is_excluded_build_input(
            "app/src/main/kotlin/com/example/MainScreen.kt", excludes))
        self.assertFalse(vc._is_excluded_build_input(
            "app/build/outputs/apk/release/app-release-unsigned.apk", excludes))

    def test_test_source_only_commit_after_apk_passes(self) -> None:
        # 1.2.2 回归场景（spatialfiles-xr）：APK 构建之后只改
        # app/src/test/.../StoreScreenScreenshotTest.kt，Gradle 认为 APK 已最新
        # 不重打包；apk_stale 必须 PASS，最新输入文件/提交都不得点名测试路径。
        now = time.time()
        old_input = now - 100_000
        apk_ts = now - 1_000
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        test_file = (
            self.root / "app" / "src" / "test" / "kotlin" / "com" / "example"
            / "fixtureapp" / "screenshot" / "StoreScreenScreenshotTest.kt"
        )
        test_file.parent.mkdir(parents=True, exist_ok=True)
        test_file.write_text(
            "package com.example.fixtureapp.screenshot\n\n"
            "class StoreScreenScreenshotTest\n", encoding="utf-8")
        android_test = self.root / "app" / "src" / "androidTest" / "kotlin" / "ExampleInstrumentedTest.kt"
        android_test.parent.mkdir(parents=True, exist_ok=True)
        android_test.write_text("class ExampleInstrumentedTest\n", encoding="utf-8")
        debug_test = self.root / "app" / "src" / "testDebug" / "kotlin" / "DebugVariantTest.kt"
        debug_test.parent.mkdir(parents=True, exist_ok=True)
        debug_test.write_text("class DebugVariantTest\n", encoding="utf-8")
        roborazzi_png = self.root / "app" / "src" / "test" / "roborazzi" / "StoreScreen.png"
        roborazzi_png.parent.mkdir(parents=True, exist_ok=True)
        roborazzi_png.write_bytes(b"\x89PNG dummy roborazzi artifact")

        self._git("init", "-q")
        self._git_commit(
            "initial fixture with build inputs and test sources",
            "2020-01-01T00:00:00 +0800",
        )
        # 提交不重写工作区 mtime；把全部构建输入（含测试文件）与 APK 时间重新
        # 固定为确定性顺序。
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        # APK 之后只修改测试源码（复现 StoreScreenScreenshotTest.kt 的改动）。
        test_file.write_text(
            test_file.read_text(encoding="utf-8") + "\n// touch screenshot test only\n",
            encoding="utf-8",
        )
        test_ts = time.time()
        os.utime(test_file, (test_ts, test_ts))
        self._git_commit("test(screenshot): update StoreScreenScreenshotTest")

        fresh = vc.collect_build_input_freshness(self.root)
        self.assertEqual(fresh.file_source, "git ls-files")
        self.assertIsNotNone(fresh.file_ts)
        self.assertLess(
            fresh.file_ts, apk_ts,
            msg=f"最新构建输入文件不应是测试文件：{fresh.file_label}",
        )
        self.assertFalse(fresh.file_label.startswith("app/src/test"), fresh.file_label)
        self.assertNotIn("StoreScreenScreenshotTest", fresh.file_label)
        self.assertIsNotNone(fresh.commit_ts)
        self.assertLess(
            fresh.commit_ts, apk_ts,
            msg="只改测试的提交必须被 pathspec 排除，最新输入提交应仍是初始提交",
        )
        self.assertIn("initial fixture", fresh.commit_label)

        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        self.assertEqual(findings[0].status, "PASS", msg=findings[0].message)
        self.assertIn("同步", findings[0].message)
        self.assertNotIn("StoreScreenScreenshotTest", findings[0].message)
        self.assertFalse(any(f.status == "WARN" for f in findings))

    def test_main_source_commit_after_apk_still_warns(self) -> None:
        # 对照用例：APK 之后改 app/src/main 主源码（真正的构建输入）-> WARN，
        # 且消息点名该主源码文件。
        now = time.time()
        old_input = now - 100_000
        apk_ts = now - 1_000
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        self._git("init", "-q")
        self._git_commit("initial fixture with build inputs", "2020-01-01T00:00:00 +0800")
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        main_file = (
            self.root / "app" / "src" / "main" / "kotlin" / "com" / "example"
            / "fixtureapp" / "MainScreen.kt"
        )
        main_file.parent.mkdir(parents=True, exist_ok=True)
        main_file.write_text(
            "package com.example.fixtureapp\n\nclass MainScreen\n", encoding="utf-8")
        main_ts = time.time()
        os.utime(main_file, (main_ts, main_ts))
        self._git_commit("feat(app): change main source after apk")

        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        finding = findings[0]
        self.assertEqual(finding.status, "WARN", msg=finding.message)
        rel = main_file.relative_to(self.root).as_posix()
        self.assertIn(rel, finding.message)
        self.assertIn(vc.format_local_time(main_ts), finding.message)
        self.assertIn("./gradlew assembleRelease", finding.hint)

    def test_test_source_future_mtime_ignored_in_filesystem_fallback(self) -> None:
        # 非 git 仓回退文件系统遍历时，测试源集/变体目录/Roborazzi 产物的未来
        # mtime 同样不得作为构建输入信号 -> apk_stale PASS。
        now = time.time()
        old_input = now - 100_000
        apk_ts = now - 1_000
        self._set_build_input_times(old_input)
        os.utime(self.apk, (apk_ts, apk_ts))

        future = now + 3600
        test_file = (
            self.root / "app" / "src" / "test" / "kotlin" / "screenshot"
            / "StoreScreenScreenshotTest.kt"
        )
        test_file.parent.mkdir(parents=True, exist_ok=True)
        test_file.write_text("class StoreScreenScreenshotTest\n", encoding="utf-8")
        os.utime(test_file, (future, future))
        debug_file = self.root / "app" / "src" / "testDebug" / "kotlin" / "DebugVariantTest.kt"
        debug_file.parent.mkdir(parents=True, exist_ok=True)
        debug_file.write_text("class DebugVariantTest\n", encoding="utf-8")
        os.utime(debug_file, (future, future))
        roborazzi_png = self.root / "app" / "src" / "test" / "roborazzi" / "shot.png"
        roborazzi_png.parent.mkdir(parents=True, exist_ok=True)
        roborazzi_png.write_bytes(b"png")
        os.utime(roborazzi_png, (future, future))

        fresh = vc.collect_build_input_freshness(self.root)
        self.assertEqual(fresh.file_source, "filesystem walk")
        self.assertIsNotNone(fresh.file_ts)
        self.assertLess(fresh.file_ts, apk_ts, msg=fresh.file_label)
        self.assertNotIn("src/test", fresh.file_label)
        self.assertNotIn("testDebug", fresh.file_label)

        rep = self._run_check()
        findings = self._staleness(rep)
        self.assertEqual(len(findings), 1)
        self.assertEqual(findings[0].status, "PASS", msg=findings[0].message)

    def test_missing_apk_adds_no_staleness_message(self) -> None:
        # APK 不存在时保持既有行为：不追加 apk_stale 消息。
        self.apk.unlink()
        rep = self._run_check()
        self.assertEqual(self._staleness(rep), [])


if __name__ == "__main__":
    unittest.main(verbosity=2)
