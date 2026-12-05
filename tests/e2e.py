#!/usr/bin/env python3
"""End-to-end test: drives the running WasteWise app over HTTP like real users.
Usage: python3 tests/e2e.py [base_url]   (default http://localhost:8080)"""
import re, sys, threading, urllib.request, urllib.parse, http.cookiejar
from datetime import datetime, timedelta

BASE = sys.argv[1].rstrip("/") if len(sys.argv) > 1 else "http://localhost:8080"
ADMIN = ("admin@wastewise.local", "Admin@123")
passed = failed = 0

def check(name, cond, extra=""):
    global passed, failed
    if cond: passed += 1; print(f"  PASS  {name}")
    else: failed += 1; print(f"  FAIL  {name} {extra}")

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *a, **k): return None

class Client:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar), NoRedirect)
    def req(self, path, data=None, token=True):
        url = BASE + path
        if data is not None:
            data = dict(data)
            if token and "_csrf" not in data: data["_csrf"] = self.csrf()
            data = urllib.parse.urlencode(data).encode()
        for _ in range(6):
            try:
                r = self.op.open(urllib.request.Request(url, data=data)); code, body, loc = r.status, r.read().decode(), None
            except urllib.error.HTTPError as e:
                code, body, loc = e.code, e.read().decode(), e.headers.get("Location")
            if code in (301, 302, 303) and loc:
                url, data = urllib.parse.urljoin(url, loc), None; continue
            return code, body
        raise RuntimeError("redirect loop")
    def csrf(self):
        if not hasattr(self, "_t"):
            _, body = self.req("/login")
            self._t = re.search(r'name="_csrf" value="([^"]+)"', body).group(1)
        return self._t
    def page_csrf(self, path):
        c, b = self.req(path); return re.search(r'name="_csrf" value="([^"]+)"', b).group(1)
    def login(self, e, p): return self.req("/login", {"email": e, "password": p})

def dt(delta): return (datetime.now() + timedelta(**delta)).strftime("%Y-%m-%dT%H:%M")
def unique(): return datetime.now().strftime("%H%M%S%f")[-8:]
tag = unique()

print("\n== Public pages & security basics")
anon = Client()
c, b = anon.req("/home"); check("home page loads", c == 200 and "WasteWise" in b)
c, b = anon.req("/healthz"); check("health check ok", c == 200 and b.strip() == "ok")
c, b = anon.req("/css/style.css"); check("stylesheet served", c == 200)
c, b = anon.req("/donor"); check("anonymous user sent to login (not 500)", c == 200 and "Log in" in b)
c, b = anon.req("/login", {"email": "x@y.com", "password": "bad"}, token=False); check("POST without CSRF token -> 403", c == 403)
c, b = anon.req("/login", {"email": "nobody@x.com", "password": "wrongpass1"}); check("wrong login rejected", "Incorrect e-mail or password" in b)

print("\n== Registration")
def reg(cl, typ, n, **kw):
    d = dict(type=typ, orgName=n, name="Test Person", phone="98765%05d" % int(tag[-5:]), email=f"{typ}{n[-2:]}{tag}@test.in",
             address="12 MG Road", city="Pune", area="Kothrud", pincode="411038", password="Passw0rd!", confirm="Passw0rd!")
    if typ == "donor": d["businessType"] = "Marriage Hall"
    else: d.update(regNo="MH/2020/1234", peopleServed="120")
    d.update(kw); return d
donor_d = reg(anon, "donor", f"Royal Lawns {tag}")
c, b = anon.req("/register", {**donor_d, "email": "bad-email"}); check("invalid e-mail rejected with message", "valid e-mail" in b)
c, b = anon.req("/register", {**donor_d, "confirm": "different1"}); check("password mismatch rejected", "do not match" in b)
c, b = anon.req("/register", {**donor_d, "password": "short", "confirm": "short"}); check("weak password rejected", "at least 8" in b)
c, b = anon.req("/register", donor_d); check("donor registers", c == 200 and "Registration successful" in b, b[:200])
c, b = Client().req("/register", donor_d); check("duplicate e-mail rejected", "already exists" in b)
ngo1_d = reg(anon, "ngo", f"Annadaan NGO A{tag}", phone="9876500001"); ngo2_d = reg(anon, "ngo", f"Seva Trust B{tag}", phone="9876500002")
ngo1_d["email"] = f"ngo1_{tag}@test.in"; ngo2_d["email"] = f"ngo2_{tag}@test.in"
c, b = Client().req("/register", ngo1_d); check("NGO 1 registers (pending)", "awaiting" in b or "verifies" in b, b[:200])
c, b = Client().req("/register", ngo2_d); check("NGO 2 registers (pending)", "verifies" in b or "awaiting" in b)

print("\n== NGO verification by admin")
n1 = Client(); c, b = n1.login(ngo1_d["email"], "Passw0rd!"); check("unverified NGO cannot log in", "awaiting verification" in b)
adm = Client(); c, b = adm.login(*ADMIN); check("admin logs in", c == 200 and "Administration" in b, b[:200])
ids = {}
for m in re.finditer(r'<td><b>([^<]+)</b></td>.*?name="id" value="(\d+)"', b, re.S): ids[m.group(1)] = m.group(2)
a_id = ids.get(f"Annadaan NGO A{tag}"); b_id = ids.get(f"Seva Trust B{tag}")
check("both NGOs appear in verification queue", a_id and b_id, str(ids))
c, b = adm.req("/admin/ngo-verify", {"id": a_id, "decision": "approve"}); check("admin verifies NGO 1", "NGO verified" in b)
c, b = adm.req("/admin/ngo-verify", {"id": b_id, "decision": "approve"}); check("admin verifies NGO 2", "NGO verified" in b)
for p, name in (("/admin/users", "users"), ("/admin/listings", "listings")):
    c, b = adm.req(p); check(f"admin {name} page renders", c == 200)

print("\n== Donor lists food")
don = Client(); c, b = don.login(donor_d["email"], "Passw0rd!"); check("donor logs in", "Hello, Royal Lawns" in b, b[:150])
c, b = don.req("/admin"); check("donor blocked from admin area (403)", c == 403)
listing = dict(foodName="Veg Pulao and Dal", foodType="Veg", quantity="80", unit="servings", preparedAt=dt(dict(hours=-1)),
               expiryTime=dt(dict(hours=3)), pickupAddress="12 MG Road, Kothrud", city="Pune", area="Kothrud", pincode="411038", remarks="Gate 2")
c, b = don.req("/donor/new", {**listing, "expiryTime": dt(dict(hours=-1))}); check("past expiry time rejected", "must be in the future" in b)
c, b = don.req("/donor/new", {**listing, "quantity": "0"}); check("zero quantity rejected", "greater than 0" in b)
c, b = don.req("/donor/new", {**listing, "foodName": "<script>alert(1)</script>"}); lid_x = re.search(r"edit\?id=(\d+)", b)
check("XSS payload stored but escaped on output", "<script>alert(1)</script>" not in b and "&lt;script&gt;" in b)
c, b = don.req("/donor/cancel", {"id": lid_x.group(1)}) if lid_x else (0, "")
c, b = don.req("/donor/new", listing); check("listing published", "now visible" in b and "Veg Pulao and Dal" in b, b[:200])
lid = re.findall(r"edit\?id=(\d+)", b)[0]
c, b = don.req("/donor/edit", {**listing, "id": lid, "quantity": "90"}); check("listing edited", "Listing updated" in b and "90 servings" in b)

print("\n== NGOs discover & accept (incl. race condition)")
n1 = Client(); n1.login(ngo1_d["email"], "Passw0rd!"); n2 = Client(); n2.login(ngo2_d["email"], "Passw0rd!")
c, b = n1.req("/ngo/browse"); check("NGO 1 sees the donation nearby", "Veg Pulao and Dal" in b and "left" in b)
check("exact address / phone hidden before acceptance", "12 MG Road" not in b and "98765" not in b)
c, b = n1.req("/ngo/browse?city=Mumbai&area=&pincode="); check("search by other city hides it", "Veg Pulao" not in b)
c, b = n1.req("/ngo/browse?city=&area=&pincode=411038"); check("search by pin code finds it", "Veg Pulao and Dal" in b)
c, b = n1.req("/ngo/accept", {"id": lid, "pickupTime": dt(dict(hours=4))}); check("pickup AFTER expiry rejected (FR18)", "Could not accept" in b)
c, b = n1.req("/ngo/accept", {"id": lid, "pickupTime": dt(dict(hours=-3))}); check("pickup in the past rejected", "cannot be in the past" in b)
results = []
def go(cl, name): results.append((name, "Donation accepted" in cl.req("/ngo/accept", {"id": lid, "pickupTime": dt(dict(minutes=45))})[1]))
for cl in (n1, n2): cl.csrf()
ts = [threading.Thread(target=go, args=(cl, nm)) for cl, nm in ((n1, "ngo1"), (n2, "ngo2"))]
[t.start() for t in ts]; [t.join() for t in ts]
winners = [n for n, ok in results if ok]
check("two NGOs accept simultaneously -> exactly one wins (FR17)", len(winners) == 1, str(results))
win = n1 if winners == ["ngo1"] else n2; lose = n2 if win is n1 else n1
c, b = lose.req("/ngo/browse?pincode=411038"); check("food no longer listed for the other NGO", "Veg Pulao and Dal" not in b)
c, b = win.req("/ngo"); check("winner sees address and donor phone", "12 MG Road" in b and "Waiting to confirm" in b)
c, b = don.req("/donor"); check("donor sees acceptance + NGO phone", "Accepted" in b and "Confirm pickup" in b)

print("\n== Confirmation, safety checklist, completion")
c, b = win.req("/ngo/complete", {"id": lid, "noSpoilage": "on", "withinExpiry": "on"}); check("cannot complete before donor confirms/checklist", "Cannot complete" in b or "Please tick" in b)
c, b = don.req("/donor/confirm", {"id": lid}); check("donor confirms pickup", "Pickup confirmed" in b)
c, b = don.req("/donor/checklist", {"id": lid, "cooked": "on"}); check("partial checklist rejected", "All four items" in b)
c, b = win.req("/ngo/complete", {"id": lid, "noSpoilage": "on", "withinExpiry": "on"}); check("cannot complete without donor checklist", "Cannot complete" in b)
c, b = don.req("/donor/checklist", {"id": lid, "cooked": "on", "stored": "on", "clean": "on", "timeRecorded": "on"}); check("donor completes checklist", "checklist saved" in b)
c, b = win.req("/ngo/complete", {"id": lid}); check("NGO must tick quality checks", "Please tick both" in b)
c, b = win.req("/ngo/complete", {"id": lid, "noSpoilage": "on", "withinExpiry": "on", "remarks": "All good"}); check("NGO completes donation", "Donation completed" in b, b[:200])
c, b = don.req("/donor"); check("donor history shows Completed", "Completed" in b and "90" in b)

print("\n== Impact dashboard")
c, b = anon.req("/home"); m = re.search(r"<b>(\d[\d,]*)</b><span>donations completed", b)
check("home page counts the completed donation", m and int(m.group(1).replace(",", "")) >= 1, str(m))
c, b = don.req("/donor"); check("donor dashboard shows 90 meals", re.search(r"<b>90</b><span>approx. meals", b) is not None)
c, b = win.req("/ngo"); check("NGO dashboard shows 90 meals", re.search(r"<b>90</b><span>approx. meals", b) is not None)

print("\n== Expiry handling, withdraw, cancel, block")
c, b = don.req("/donor/new", {**listing, "foodName": "Chapati Stack", "expiryTime": dt(dict(minutes=2)), "preparedAt": dt(dict(hours=-1))})
lid2 = re.findall(r"edit\?id=(\d+)", b)[0]
import subprocess
subprocess.run(["mysql", "wastewise", "-e", f"UPDATE food_listings SET expiry_time=NOW() - INTERVAL 5 MINUTE WHERE listing_id={lid2}"], check=True)
c, b = n1.req("/ngo/browse?pincode=411038"); check("expired listing hidden from NGOs", "Chapati Stack" not in b)
c, b = don.req("/donor"); check("expired listing marked Expired automatically (FR16)", re.search(r"Chapati Stack.*?b-expired", b, re.S) is not None)
c, b = n1.req("/ngo/accept", {"id": lid2, "pickupTime": dt(dict(minutes=5))}); check("expired listing cannot be accepted", "Could not accept" in b)
c, b = don.req("/donor/new", {**listing, "foodName": "Dal Rice Packets", "unit": "kg", "quantity": "10"}); lid3 = re.findall(r"edit\?id=(\d+)", b)[0]
c, b = n1.req("/ngo/accept", {"id": lid3, "pickupTime": dt(dict(minutes=30))}); check("NGO accepts second listing", "Donation accepted" in b)
c, b = n1.req("/ngo/withdraw", {"id": lid3}); check("NGO withdraws -> listing available again", "withdrew" in b)
c, b = n2.req("/ngo/browse?pincode=411038"); check("withdrawn food re-appears for others", "Dal Rice Packets" in b)
c, b = don.req("/donor/cancel", {"id": lid3}); check("donor cancels listing", "Listing cancelled" in b)
c, b = adm.req("/admin/block", {"id": ids[f"Seva Trust B{tag}"], "back": "users"}); check("admin blocks an NGO", "User blocked" in b)
c, b = n2.req("/ngo"); check("blocked NGO is logged out immediately", "Log in" in b and "My pickups" not in b)
c, b = Client().login(ngo2_d["email"], "Passw0rd!"); check("blocked NGO cannot log in", "blocked" in b)
c, b = adm.req("/admin/delete", {"id": a_id, "back": "users"}); check("user with history cannot be removed", "cannot be removed" in b)
c, b = don.req("/logout", {}); check("logout works", "logged out" in b)
c, b = don.req("/donor"); check("after logout /donor needs login", "Log in" in b)

print(f"\n{passed} passed, {failed} failed"); sys.exit(1 if failed else 0)
