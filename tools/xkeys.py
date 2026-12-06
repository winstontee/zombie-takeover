#!/usr/bin/env python3
"""Tiny X11 input helper for driving the dev client under Xvfb:
   xkeys.py key F5 | click X Y | rclick | move DX DY | type "/time set day" """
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
elif cmd == "rclick":
    xtest.fake_input(d, X.ButtonPress, 3); d.sync(); time.sleep(0.08)
    xtest.fake_input(d, X.ButtonRelease, 3); d.sync()
elif cmd == "type":
    shift = d.keysym_to_keycode(XK.XK_Shift_L)
    for ch in sys.argv[2]:
        sym = XK.XK_space if ch == " " else ord(ch)
        code = d.keysym_to_keycode(sym)
        need_shift = d.keycode_to_keysym(code, 0) != sym
        if need_shift: xtest.fake_input(d, X.KeyPress, shift)
        xtest.fake_input(d, X.KeyPress, code); d.sync(); time.sleep(0.02)
        xtest.fake_input(d, X.KeyRelease, code)
        if need_shift: xtest.fake_input(d, X.KeyRelease, shift)
        d.sync(); time.sleep(0.02)
