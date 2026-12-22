"""Smoke-test a running service; Python 3 standard library only.
Usage: python scripts/smoke-test.py [base-url] [admin-key]
Creates a new link and records one click in the selected database.
"""
import sys, json, uuid, urllib.request, urllib.error
base = (sys.argv[1] if len(sys.argv)>1 else "http://localhost:8080").rstrip("/")
key = sys.argv[2] if len(sys.argv)>2 else "local-dev-key"
alias = "smoke-" + uuid.uuid4().hex[:12]
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None
opener = urllib.request.build_opener(NoRedirect)
def request(path, body=None, method="GET"):
    req = urllib.request.Request(base+path, data=json.dumps(body).encode() if body is not None else None,
        headers={"X-Admin-Key":key,"Content-Type":"application/json"}, method=method)
    try:
        with opener.open(req, timeout=15) as r:
            return r.status, r.headers, json.loads(r.read() or b"{}")
    except urllib.error.HTTPError as e:
        try: content=json.loads(e.read() or b"{}")
        except ValueError: content={}
        return e.code,e.headers,content
assert request("/api/health")[0]==200, "Backend not running"
status,_,data = request("/api/links", {"destination":"https://example.org/","alias":alias}, "POST")
assert status==201 and data["code"]==alias, (status,data)
status,headers,_ = request("/r/"+alias)
assert status==302 and headers["Location"]=="https://example.org/", (status,headers)
status,_,data = request("/api/links/"+alias+"/analytics")
assert status==200 and data["totalClicks"]==1, (status,data)
assert request("/api/links", {"destination":"https://example.net/","alias":alias}, "POST")[0]==409
print("PASS: health, create, redirect, analytics and duplicate protection.")
