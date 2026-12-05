#!/usr/bin/env python3
"""Tiny X11 input helper for driving the dev client under Xvfb: xkeys.py key F5 | click X Y | move DX DY"""
import sys, time
from Xlib import X, XK, display
from Xlib.ext import xtest

d = display.Display()
cmd = sys.argv[1]
if cmd == "key":
    code = d.keysym_to_keycode(XK.string_to_keysym(sys.argv[2]))
    xtest.fake_input(d, X.KeyPress, code); d.sync(); time.sleep(0.08)
    xtest.fake_input(d, X.KeyRelease, code); d.sync()
elif cmd == "click":
    xtest.fake_input(d, X.MotionNotify, x=int(sys.argv[2]), y=int(sys.argv[3])); d.sync(); time.sleep(0.1)
    xtest.fake_input(d, X.ButtonPress, 1); d.sync(); time.sleep(0.08)
    xtest.fake_input(d, X.ButtonRelease, 1); d.sync()
elif cmd == "move":
    for _ in range(10):
        xtest.fake_input(d, X.MotionNotify, True, x=int(sys.argv[2]) // 10, y=int(sys.argv[3]) // 10); d.sync(); time.sleep(0.02)
