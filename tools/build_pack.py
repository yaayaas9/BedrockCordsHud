import json,os,zipfile,io
from PIL import Image,ImageDraw
R='/home/claude/co/'; P=R+'pack/'
for d in ('ui/cordshud','font'): os.makedirs(P+d,exist_ok=True)
def w(p,o): open(P+p,'w').write(json.dumps(o,indent=1))
V=[1,2,0]
w('manifest.json',{"format_version":2,"header":{"name":"Bedrock Cords HUD","description":"Made by Yousef. Shows your exact coordinates like Java. Needs the matching server mod.","uuid":"a94e2d17-6b38-4f05-8c71-3e5d0b9f62c4","version":V,"min_engine_version":[1,21,0]},
 "modules":[{"type":"resources","uuid":"17c5f8ab-93d2-4e6c-a0b4-d86e1f7a2359","version":V}]})
# The game's own letters as characters of this pack. Row 0 of a cell lands 1 below the label's top, where normal text starts
A=Image.open(io.BytesIO(zipfile.ZipFile('/mnt/user-data/uploads/26.4.1/minecraft-merged.jar').read('assets/minecraft/textures/font/ascii.png'))).convert('RGBA')
G=Image.new('RGBA',(256,256),(0,0,0,0)); CH="0123456789XYZ:,.-"
for i,c in enumerate(CH):
    o=ord(c); cell=A.crop((o%16*8,o//16*8,o%16*8+8,o//16*8+8)); l,_,r,_=cell.getchannel('A').getbbox()
    for y in range(8):
        for x in range(l,r):
            if cell.getpixel((x,y))[3]>100: G.putpixel((i%16*16+x-l,i//16*16+y),(255,255,255,255))
G.save(P+'font/glyph_F4.png')
def view(e,t,src=None):
    b={"binding_type":"view","source_property_name":e,"target_property_name":t}
    if src: b.update({"source_control_name":src,"resolve_sibling_scope":True})
    return b
def keeper(key): return {"type":"panel","size":[0,0],"$update_string":"geyseropt:cooldown:","bindings":[{"binding_name":"#tip_text","binding_condition":"always"},
  {"binding_name":"#tip_text","binding_name_override":"#preserved_text","binding_condition":"visibility_changed"},
  view("(not (#tip_text = #preserved_text) and not ((#tip_text - $update_string) = #tip_text))","#visible")]}
has=lambda src,t: view(f"(not ((#preserved_text - 'y{t}') = #preserved_text))","#visible",src)
def room(size,src,t): return {"type":"panel","size":size,"bindings":[has(src,t)]}
def text(place): return {"type":"label","text":"#cords","localize":False,"shadow":True,"color":[1,1,1],"layer":20,"offset":[-1,0],"$update_string":"geyseropt:cooldown:","bindings":[
  view("(#preserved_text - $update_string)","#texto","cords_data"),view("(#texto - ('%.320s' * #texto))","#cords"),has("cords_data",place)]}
pads=lambda first: [{f"pad_{first}{k}":room([1<<k,10],"cords_data",chr(ord(first)+k))} for k in range(9)]
K={"cords_data":keeper("cordshud")}
row=[K,{"push":room(["fill",1],"cords_data","T")}]+pads('A')+[{"cords":text("V")}]+pads('0')
w('ui/cordshud/ui.json',{"namespace":"cordshud","place":{"type":"stack_panel","orientation":"vertical","size":["100% - 6px","100%c"],"controls":[K,{"map_room":room(["100%",68],"cords_data","M")},{"fps_room":room(["100%",11],"cords_data","N")},
  {"row":{"type":"stack_panel","orientation":"horizontal","size":["100%",10],"controls":row}}]},
 "keeper":keeper("cordshud"),"space":room(["100%",12],"cordshud_data","S")})
w('ui/_ui_defs.json',{"ui_defs":["ui/cordshud/ui.json"]})
at=lambda a,o:{"anchor_from":a,"anchor_to":a,"offset":o,"layer":2}
w('ui/hud_screen.json',{"namespace":"hud",
 "root_panel":{"modifications":[{"array_name":"controls","operation":"insert_back","value":[{"bedrock_cords@cordshud.place":at("top_left",[2,6])}]}]},
 "root_panel/chat_stack":{"modifications":[{"array_name":"controls","operation":"insert_front","value":[{"cordshud_data@cordshud.keeper":{}},{"cordshud_space@cordshud.space":{}}]}]}})
ic=Image.new('RGBA',(26,26),(24,26,32,255))
for k,(c,col) in enumerate(zip("XYZ",((240,90,80),(120,230,110),(100,160,255)))):
    g=G.crop((CH.index(c)*16,0,CH.index(c)*16+5,7)); ic.paste(Image.new('RGBA',(5,7),col+(255,)),(3+k*7,9),g)
ic.resize((130,130),0).crop((1,1,129,129)).save(P+'pack_icon.png')
z=zipfile.ZipFile(R+'dist/Bedrock_Cords_HUD.mcpack','w',zipfile.ZIP_DEFLATED)
for a,_,fs in os.walk(P):
    for n in sorted(fs): z.write(os.path.join(a,n),os.path.relpath(os.path.join(a,n),P))
z.close()
# Picture of the result, drawn from the pack's own characters
def draw(s,K=4):
    im=Image.new('RGB',(150*K,12*K),(70,90,50)); 
    for dx,col in ((1,(62,62,62)),(0,(255,255,255))):
        x=0
        for c in s:
            if c==' ': x+=4; continue
            i=CH.index(c); g=G.crop((i%16*16,i//16*16,i%16*16+16,i//16*16+16)); wd=g.getbbox()[2]
            for yy in range(8):
                for xx in range(wd):
                    if g.getpixel((xx,yy))[3]: ImageDraw.Draw(im).rectangle(((x+xx+dx)*K,(yy+1+dx)*K,(x+xx+dx+1)*K-1,(yy+2+dx)*K-1),fill=col)
            x+=wd+1
    print(s,'width',x); return im
draw("X: -120.00, Y: 64.00, Z: -34.90").save(R+'m/line.png'); draw("X: 1234567.89, Y: -3, Z: 50").save(R+'m/line2.png')
