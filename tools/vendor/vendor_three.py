#!/usr/bin/env python3
"""Write the 3D engine of the car on Home, androidApp/src/main/assets/car3d/three.js, from npm.

	python tools/vendor/vendor_three.py

It bundles only the parts of three.js that car-view.js uses, and puts both licenses at the top of
the file. Needs node and npm. Name the versions in THIRD_PARTY_NOTICES.md. Safe to rerun.
"""

import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "androidApp/src/main/assets/car3d/three.js"
THREE = "three@0.170.0"
ESBUILD = "esbuild@0.25.0"
ENTRY = """
export {
  ACESFilmicToneMapping, Box3, CanvasTexture, DirectionalLight, Mesh, MeshBasicMaterial, PerspectiveCamera, PlaneGeometry,
  PMREMGenerator, Raycaster, Scene, Vector2, Vector3, WebGLRenderer,
} from 'three';
export { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
export { MeshoptDecoder } from 'three/addons/libs/meshopt_decoder.module.js';
export { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js';
"""
HOLDERS = {
	"three.js 0.170.0": "Copyright © 2010-2024 three.js authors",
	"The decoder of meshoptimizer 0.18, inside three.js": "Copyright (c) 2016-2022 Arseny Kapoulkine",
}


def banner(licence):
	terms = licence[licence.index("Permission is hereby granted"):].strip()
	holders = "\n".join(f"{work}. {holder}." for work, holder in HOLDERS.items())
	return f"/*! The MIT License\n\n{holders}\n\n{terms}\n*/"


def main():
	with tempfile.TemporaryDirectory() as name:
		work = Path(name)
		subprocess.run(["npm", "install", "--silent", "--prefix", work, THREE, ESBUILD], check=True)
		(work / "entry.js").write_text(ENTRY, encoding="utf-8")
		licence = (work / "node_modules/three/LICENSE").read_text(encoding="utf-8")
		subprocess.run(
			[work / "node_modules/.bin/esbuild", work / "entry.js", "--bundle", "--minify", "--format=esm", "--target=es2020",
				"--legal-comments=none", "--charset=utf8", f"--banner:js={banner(licence)}", f"--outfile={OUT}"],
			check=True,
		)


if __name__ == "__main__":
	main()
