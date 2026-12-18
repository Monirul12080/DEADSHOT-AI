import unittest

from generate_deadshot_keywords import build_keyword_line, validate_keyword_file


class DeadshotKeywordGenerationTests(unittest.TestCase):
    def setUp(self):
        self.vocabulary = {"▁", "▁DE", "AD", "SH", "OT", "FORE", "VER"}

    def test_builds_tagged_bpe_phrase(self):
        value = build_keyword_line(["▁DE", "AD", "SH", "OT"], self.vocabulary)
        self.assertEqual("▁DE AD SH OT @DEADSHOT\n", value)
        self.assertTrue(validate_keyword_file(value, self.vocabulary))

    def test_rejects_piece_not_in_model_vocabulary(self):
        with self.assertRaisesRegex(ValueError, "absent from tokens.txt"):
            build_keyword_line(["▁DE", "AD", "MISSING"], self.vocabulary)

    def test_rejects_phrase_without_word_boundary(self):
        with self.assertRaisesRegex(ValueError, "word-boundary"):
            build_keyword_line(["DE", "AD"], self.vocabulary)

    def test_validator_rejects_sample_keyword_and_multiple_phrases(self):
        self.assertFalse(validate_keyword_file("FORE VER @FOREVER\n", self.vocabulary))
        self.assertFalse(
            validate_keyword_file(
                "▁DE AD SH OT @DEADSHOT\nFORE VER @FOREVER\n",
                self.vocabulary,
            )
        )

    def test_validator_rejects_plain_text_as_bpe(self):
        self.assertFalse(validate_keyword_file("DEADSHOT @DEADSHOT\n", self.vocabulary))


if __name__ == "__main__":
    unittest.main()
