import ast
import re
import unittest
from pathlib import Path

PACKAGE = Path(__file__).resolve().parents[1]
RUNS_SIFT = re.compile(r"sift|^extract_features$|^match_(exhaustive|sequential|spatial|vocabtree|image_pairs)$", re.IGNORECASE)
NOT_FOR_SALE = re.compile(r"mask2former|superpoint|superglue", re.IGNORECASE)


def words_in(source: str) -> set[str]:
    words = set()
    for node in ast.walk(ast.parse(source)):
        if isinstance(node, ast.Attribute):
            words.add(node.attr)
        elif isinstance(node, ast.Name):
            words.add(node.id)
        elif isinstance(node, ast.alias):
            words.add(node.name)
        elif isinstance(node, ast.keyword) and node.arg:
            words.add(node.arg)
        elif isinstance(node, ast.Constant) and isinstance(node.value, str):
            words.add(node.value)
    return words


def shipped_words() -> set[str]:
    return set().union(*(words_in(file.read_text(encoding="utf-8")) for file in PACKAGE.glob("*.py")))


class LicenceSelftest(unittest.TestCase):
    def test_no_sift_is_configured(self) -> None:
        self.assertEqual({word for word in shipped_words() if RUNS_SIFT.search(word)}, set())

    def test_no_noncommercial_weights_are_named(self) -> None:
        self.assertEqual({word for word in shipped_words() if NOT_FOR_SALE.search(word)}, set())

    def test_the_check_sees_each_way_to_configure_sift(self) -> None:
        for source in (
            "options.type = pycolmap.FeatureExtractorType.SIFT",
            "options = FeatureMatchingOptions(type='SIFT_LIGHTGLUE')",
            "pycolmap.extract_features(database, photos)",
            "pycolmap.match_image_pairs(database)",
            "from pycolmap import match_exhaustive",
        ):
            with self.subTest(source):
                self.assertTrue(any(RUNS_SIFT.search(word) for word in words_in(source)))


if __name__ == "__main__":
    unittest.main()
