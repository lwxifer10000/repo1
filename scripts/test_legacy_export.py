import importlib.util, json, unittest, xml.etree.ElementTree as ET
from pathlib import Path
spec=importlib.util.spec_from_file_location("legacy",Path(__file__).with_name("export-legacy-11.8.py"))
legacy=importlib.util.module_from_spec(spec);spec.loader.exec_module(legacy)

class Recovery(unittest.TestCase):
    def fixture(self, uri=None):
        root=ET.Element("map")
        holding={"m":0,"g":10,"p":999,"cost":1250,"name":"fixture"}
        if uri: holding["photo45"]=uri
        for k,v in {"hold33":[holding],"alerts33":[{"m":0,"v":100,"fired":True}],"sales38":[{"m":1,"g":5,"p":925,"cost":20,"sale":30,"sold":1700000000000}],"history37":[{"time":1700000000000,"value":1400,"cost":1250}],"alerts38":[{"kind":1,"m":0,"v":10}]}.items(): ET.SubElement(root,"string",name=k).text=json.dumps(v)
        ET.SubElement(root,"string",name="currency").text="RON"
        ET.SubElement(root,"string",name="secret_fixture").text="not-exported"
        return ET.tostring(root)
    def test_complete_recovery(self):
        b=legacy.make_backup(self.fixture("content://fixture/photo"),lambda *a:(b"fake-image","image/png"))
        self.assertEqual([len(b[k]) for k in legacy.COLLECTIONS],[1]*5)
        self.assertFalse(b["alerts33"][0]["fired"])
        self.assertEqual(len(b["attachments"]),1)
        self.assertNotIn("not-exported",json.dumps(b))
        self.assertEqual(b["settings"]["currency"],"RON")
    def test_missing_attachment_fails(self):
        with self.assertRaises(ValueError): legacy.make_backup(self.fixture("content://fixture/photo"),lambda *a:(b"","image/png"))
    def test_bad_preference_fails(self):
        with self.assertRaises(ValueError): legacy.make_backup(b"<wrong/>",lambda *a:None)
if __name__=="__main__": unittest.main()
