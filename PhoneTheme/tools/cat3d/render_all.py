# render_all.py - all widget pictures: t0..t4 = tail swing (eyes open), half/shut = blink and sleep, trick0/1 = own move,
# belly0/1 = tickled, bite0/1 = grabs the finger, pet0/1 = head stroked, lookl/r/u = eyes follow the finger
import subprocess, sys, os
OUT = sys.argv[1]; os.makedirs(OUT, exist_ok=True); H = os.path.dirname(os.path.abspath(__file__))
SHOTS = [("t2","idle",.5,1),("belly0","belly",.25,1),("bite0","bite",.25,1),("belly1","belly",.75,1),("bite1","bite",.75,1),("pet0","pet",.25,1),("pet1","pet",.75,1),("trick0","trick",.25,1),("trick1","trick",.75,1),
         ("lookl","lookl",.5,1),("lookr","lookr",.5,1),("looku","looku",.5,1),("shut","idle",.5,0),("half","idle",.5,.45),("t0","idle",0,1),("t1","idle",.22,1),("t3","idle",.78,1),("t4","idle",1,1)]
for n, p, t, e in SHOTS:
    for c in ("highlow","chiro","euro","ferrero"):
        f = os.path.join(OUT, "%s_%s.png" % (c, n))
        if n == "t4" and c in ("euro", "ferrero"): t = {"euro": .88, "ferrero": .84}[c]      # the thick tails would leave the picture
        if not os.path.exists(f): subprocess.run([sys.executable, os.path.join(H, "cat3d.py"), c, p, str(t), str(e), f, "540", "32"], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL); print(n, c, flush=True)
