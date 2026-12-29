from pathlib import Path
from zipfile import ZipFile
import xml.etree.ElementTree as ET
ns = '{http://schemas.android.com/apk/res/android}'
folder = Path('out/widget-res')
with ZipFile('out/Waktu.apk') as apk:
    assert apk.testzip() is None
    for name in ['mini','card','next_only','medium','timetable']:
        for prefix,ink in [('', '@color/ink'),('light_','#15191C'),('dark_','#FFFFFF')]:
            file='res/layout/'+prefix+name+'.xml'
            assert file in apk.namelist()
            duplicate='res/layout/reload_'+prefix+name+'.xml'
            assert duplicate in apk.namelist()
            assert (folder/'layout'/('reload_'+prefix+name+'.xml')).read_bytes()==(folder/'layout'/(prefix+name+'.xml')).read_bytes()
            tree=ET.parse(folder/'layout'/(prefix+name+'.xml'))
            ids={node.get(ns+'id','').split('/')[-1] for node in tree.iter()}
            assert 'card' in ids
            if name!='timetable':
                assert {'title','hour','skyBase','skyArt','skyExit','blurLeft'} <= ids
                if name!='mini':assert {'info','timer'} <= ids
            for node in tree.iter():
                tag=node.get(ns+'id','')
                if tag=='@+id/skyArt' or tag.startswith('@+id/skyTiny'):assert node.tag=='FrameLayout'
            if name=='timetable':assert {'skyTiny'+str(i) for i in range(5)}<=ids
            if name=='mini':assert not ids.intersection({'date','timer','info','blurRight','blurBottom','p0'})
            if name=='card':assert {'date','blurRight'} <= ids
            if name not in ['mini','next_only']:
                assert {'blurBottom',*[f'{p}{i}' for p in ['p','c'] for i in range(5)]} <= ids
                assert {f'symbol{i}' for i in range(5)}<=ids
            if name=='timetable':
                for i in range(5):
                    assert any([v.get(ns+'id') for v in group]==[f'@+id/skyTiny{i}',f'@+id/symbol{i}'] for group in tree.iter('FrameLayout'))
            for node in tree.iter():
                assert ns+'typeface' not in node.attrib and ns+'fontFamily' not in node.attrib
                if ns+'textColor' in node.attrib:assert node.get(ns+'textColor')==ink
                drawable=node.get(ns+'background','')
                if drawable:assert drawable.startswith('@drawable/'+(prefix.replace('dark_','') if prefix else 'auto_'))
    for suffix,color,ref in [('','#15191C','@drawable/light_panel'),('-night','#FFFFFF','@drawable/panel')]:
        theme=ET.parse(folder/('values'+suffix)/'appearance.xml')
        assert theme.find("./color[@name='ink']").text==color
        assert theme.find("./item[@name='auto_panel']").text==ref
    provider=ET.parse(folder/'xml/mini_widget.xml').getroot()
    assert provider.get(ns+'targetCellWidth')==provider.get(ns+'targetCellHeight')=='2'
    print('15 layouts, Auto day/night, device font and Mini 2x2 verified')
manifest=ET.parse("AndroidManifest.xml")
receivers={r.get(ns+"name"):r for r in manifest.findall("./application/receiver")}
expected=[
    ("Next",4,1,"next_only"),("Times",4,1,"timetable"),
    ("Medium",4,2,"medium"),("Full",4,3,"card"),("Mini",2,2,"mini")]
with ZipFile("out/Waktu.apk") as apk:
    for provider,w,h,layout in expected:
        receiver=receivers["."+provider+"Widget"]
        meta=receiver.find("meta-data").get(ns+"resource")
        path=meta[1:]+".xml"
        assert "res/"+path in apk.namelist()
        xml=ET.parse(folder/path).getroot()
        assert xml.get(ns+"targetCellWidth")==str(w)
        assert xml.get(ns+"targetCellHeight")==str(h)
        assert xml.get(ns+"initialLayout")=="@layout/"+layout
        assert xml.get(ns+"resizeMode")=="horizontal|vertical"
editor=manifest.find("./application/activity[@"+ns+"name='.EditWidget']")
assert editor is not None and editor.get(ns+'exported')=='true'
assert editor.find('intent-filter/action').get(ns+'name')=='android.appwidget.action.APPWIDGET_CONFIGURE'
for receiver in receivers.values():
    path=receiver.find("meta-data").get(ns+"resource")[1:]+".xml"
    provider=ET.parse(folder/path).getroot()
    assert provider.get(ns+'previewImage')=='@drawable/glyph2'
    assert 'hide_from_picker' not in provider.get(ns+'widgetFeatures','')
    if path=='xml/widget.xml':
        assert provider.get(ns+'configure') is None
        continue
    assert provider.get(ns+'configure')=='id.waktu.lokal.EditWidget'
    features=set(provider.get(ns+'widgetFeatures').split('|'))
    assert {'reconfigurable','configuration_optional'}<=features

assert len(receivers)==6
print("Five editable providers and one visible standard provider verified")

with ZipFile("out/Waktu.apk") as apk:
    for phase in range(5):
        for kind in ['small','wide']:
            path=f'layout/play_{kind}_{phase}.xml'
            assert 'res/'+path in apk.namelist()
            player=ET.parse(folder/path).getroot()
            assert player.tag=='ViewFlipper' and player.get(ns+'autoStart')=='true'
            assert int(player.get(ns+'flipInterval'))*len(player)==12000
            for i,frame in enumerate(player):
                assert frame.get(ns+'src')==f'@drawable/frame_{phase}_{i}'
            images={apk.read(f'res/drawable-nodpi-v4/frame_{phase}_{i}.webp') for i in range(48)}
            assert len(images)==48
print("10 launcher players, each with 48 unique frames over 12 seconds")
