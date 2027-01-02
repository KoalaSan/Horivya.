import json
import unittest
from unittest.mock import patch, MagicMock
import urllib.error
from pathlib import Path
import sys
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import alpha_release_plan as plan


def fixture():
    tag="v1.1.117-alpha"
    return dict(tag_name=tag,name="Horivya 1.1.7",draft=False,prerelease=True,assets=[
        dict(name=name,digest="sha256:"+digest,state="uploaded",size=size,
             browser_download_url=f"https://github.com/{plan.REPO}/releases/download/{tag}/{name}")
        for name,digest,size in [
            ("Horivya-v1.1.7.apk","25290cef27dd811f01087a2166c18805a3ee2fee4af6bcc369b7c12031cfcec1",5551990),
            ("Horivya-v1.1.7.apk.sha256","306a4d760be53375906e10d6b4def6c2d85e17faccc66c63176fd3028baf25aa",85),
        ]
    ])


class AlphaReleasePlanTest(unittest.TestCase):
    def test_exact_published_alpha_skips_build(self):
        name,code,tag=plan.parse_version("versionCode=117\nversionName=1.1.7\nreleaseTag=v1.1.117-alpha\n")
        self.assertEqual((name,code,tag),("1.1.7",117,"v1.1.117-alpha"))
        self.assertEqual(plan.evaluate_release(name,tag,fixture()),"published")

    def test_new_release_runs_normal_build(self):
        self.assertEqual(plan.evaluate_release("1.1.8","v1.1.118-alpha",None),"new")

    def test_broken_existing_release_never_rebuilds(self):
        for mutation in (
            lambda r:r.update(draft=True),
            lambda r:r.update(prerelease=False),
            lambda r:r.update(name="Horivya 1.1.6"),
            lambda r:r["assets"].pop(),
            lambda r:r["assets"][0].update(digest=None),
            lambda r:r["assets"][1].update(browser_download_url="https://elsewhere.test/asset"),
        ):
            release=fixture();mutation(release)
            with self.assertRaises(ValueError):
                plan.evaluate_release("1.1.7","v1.1.117-alpha",release)

    def test_mismatch_tag_rejected(self):
        with self.assertRaises(ValueError):
            plan.parse_version("versionCode=117\nversionName=1.1.7\nreleaseTag=v1.1.118-alpha")

    @patch("alpha_release_plan.urllib.request.build_opener")
    def test_404_only_means_new(self,build):
        build.return_value.open.side_effect=urllib.error.HTTPError("url",404,"not found",None,None)
        self.assertIsNone(plan.fetch_release("v1.1.118-alpha",plan.REPO,"read-only"))
        for code in (301,403,429,500):
            build.return_value.open.side_effect=urllib.error.HTTPError("url",code,"failed",None,None)
            with self.assertRaises(RuntimeError): plan.fetch_release("v1.1.118-alpha",plan.REPO,"read-only")

    @patch("alpha_release_plan.urllib.request.build_opener")
    def test_other_repository_never_gets_token(self,build):
        with self.assertRaises(ValueError):
            plan.fetch_release("v1.1.118-alpha","other/project","read-only")
        build.assert_not_called()


if __name__=="__main__":
    unittest.main()
