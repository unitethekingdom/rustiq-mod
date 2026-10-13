"""Read-only inspection of saved Rustcraft block entities, with no game dependency."""
import io, json, struct, sys, zlib, gzip
from pathlib import Path

def parse(data):
    stream=io.BytesIO(data)
    def read(fmt):
        size=struct.calcsize(fmt)
        return struct.unpack(fmt,stream.read(size))[0]
    def string():return stream.read(read('>H')).decode('utf-8','replace')
    def value(tag):
        if tag in range(1,7):return read({1:'>b',2:'>h',3:'>i',4:'>q',5:'>f',6:'>d'}[tag])
        if tag==7:return stream.read(read('>i')).hex()
        if tag==8:return string()
        if tag==9:
            child=read('>B');length=read('>i');return [value(child) for _ in range(length)]
        if tag==10:
            result={}
            while (child:=read('>B'))!=0:
                name=string();result[name]=value(child)
            return result
        if tag in (11,12):
            length=read('>i');return [read('>i' if tag==11 else '>q') for _ in range(length)]
        raise ValueError(tag)
    tag=read('>B');string();return value(tag)

def entities(folder):
    for file in (Path(folder)/'region').glob('*.mca'):
        data=file.read_bytes()
        for slot in range(1024):
            address=int.from_bytes(data[slot*4:slot*4+3],'big')*4096
            if not address:continue
            length=int.from_bytes(data[address:address+4],'big');compression=data[address+4];chunk=data[address+5:address+4+length]
            if compression==2:chunk=zlib.decompress(chunk)
            elif compression==1:chunk=gzip.decompress(chunk)
            elif compression!=3:continue
            root=parse(chunk)
            for entity in root.get('block_entities',root.get('Level',{}).get('TileEntities',[])):
                if entity.get('id','').startswith('rustcraft:'):yield entity

if __name__=='__main__':
    found=list(entities(sys.argv[1]));roots=[]
    for e in found:
        if 'pieces' in e:
            roots.extend(p for p in e['pieces'] if (p['root']&0xffffffffffffffff)==((e['x']&0x3ffffff)<<38 | (e['z']&0x3ffffff)<<12 | e['y']&0xfff))
        elif 'anchor' in e:
            pos=((e['x']&0x3ffffff)<<38 | (e['z']&0x3ffffff)<<12 | e['y']&0xfff)
            if (e['anchor']&0xffffffffffffffff)==pos:roots.append(e)
    print(json.dumps({'cells':len(found),'roots':len(roots),'pieces':roots},ensure_ascii=False,indent=2))
