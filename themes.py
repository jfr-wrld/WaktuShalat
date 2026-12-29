"""Generate forced light/dark layouts and resource-qualified Auto layouts for RemoteViews."""
from pathlib import Path
import shutil
import xml.etree.ElementTree as ET

out = Path("out/widget-res")
if out.exists():
    shutil.rmtree(out)
shutil.copytree("res",out)
ns = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android",ns[1:-1])
palette = {"light":("#15191C","#38FFFFFF"), "dark":("#FFFFFF","#90000000")}
names = ["panel","strip","ribbon","pin"] + ["glyph"+str(i) for i in range(5)]
pin = (out/"drawable/pin.xml").read_text()
(out/"drawable/light_pin.xml").write_text(pin.replace("#FFFFFF","#25272B").replace("#45474A","#F4F4F4"))
for theme,(ink,shadow) in palette.items():
    folder = out/("values-night" if theme=="dark" else "values")
    folder.mkdir(exist_ok=True)
    resources = ET.Element("resources")
    ET.SubElement(resources,"color",name="ink").text=ink
    ET.SubElement(resources,"color",name="shade").text=shadow
    for name in names:
        target = ("light_" if theme=="light" else "")+name
        ET.SubElement(resources,"item",type="drawable",name="auto_"+name).text="@drawable/"+target
    ET.ElementTree(resources).write(folder/"appearance.xml")
# Frame playback hosted by the launcher, without app-side frame alarms.
for direction,start,end in [('in',0,1),('out',1,0)]:
    fade=ET.Element('alpha',{ns+'fromAlpha':str(start),ns+'toAlpha':str(end),
        ns+'duration':'240',ns+'interpolator':'@android:anim/linear_interpolator'})
    ET.ElementTree(fade).write(out/'anim'/('frame_'+direction+'.xml'))
match={ns+'layout_width':'match_parent', ns+'layout_height':'match_parent'}
for phase in range(5):
    for scale,kind in [('fitXY','wide'),('fitCenter','small')]:
        flip=ET.Element('ViewFlipper',{**match,ns+'autoStart':'true',ns+'flipInterval':'250',
          ns+'animateFirstView':'false',ns+'inAnimation':'@anim/frame_in',ns+'outAnimation':'@anim/frame_out'})
        for i in range(48):
            ET.SubElement(flip,'ImageView',{**match,ns+'scaleType':scale,
             ns+'src':f'@drawable/frame_{phase}_{i}',ns+'importantForAccessibility':'no'})
        ET.ElementTree(flip).write(out/'layout'/f'play_{kind}_{phase}.xml')
for layout in Path("res/layout").glob("*.xml"):
    for mode in ["auto","light","dark"]:
        tree = ET.parse(layout)
        # Static imagery survives launcher animation failure or reapplication.
        for parent in list(tree.iter()):
            for item in list(parent):
                if item.get(ns+"id")=="@+id/skyArt":
                    base=ET.Element("ImageView",dict(item.attrib))
                    base.set(ns+"id","@+id/skyBase")
                    parent.insert(list(parent).index(item),base)
                ident=item.get(ns+'id','')
                if ident=='@+id/skyArt' or ident.startswith('@+id/skyTiny'):
                    item.tag='FrameLayout'
                    item.attrib.pop(ns+'scaleType',None)
                src=item.get(ns+"src","")
                if src.startswith("@drawable/glyph"):
                    item.set(ns+"id","@+id/symbol"+src[-1])
                    if layout.name=="timetable.xml":
                        parent.remove(item)
                        parent.append(item)
                        parent[0].set(ns+"alpha","0.65")
        ink,shadow=palette.get(mode,("@color/ink","@color/shade"))
        for node in tree.iter():
            for key,value in node.attrib.items():
                if key==ns+"textColor": node.set(key,ink)
                if key==ns+"shadowColor": node.set(key,shadow)
                if mode!="dark" and value.startswith("@drawable/") and value.split("/")[1] in names:
                    node.set(key,value.replace("@drawable/","@drawable/"+mode+"_"))
        prefix = "" if mode=="auto" else mode+"_"
        tree.write(out/"layout"/(prefix+layout.name),encoding="unicode")
        # A second layout ID forces a fresh inflate when a launcher reuses old views.
        tree.write(out/"layout"/("reload_"+prefix+layout.name),encoding="unicode")
