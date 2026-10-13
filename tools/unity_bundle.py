"""Read selected UnityFS blocks instead of allocating entire multi-GB bundles."""
from bisect import bisect_right
from functools import lru_cache
import lz4.block
import lzma
import struct
import io

class NodeStream(io.RawIOBase):
    def __init__(self,bundle,name): self.bundle=bundle; self.name=name; self.position=0
    def readable(self):return True
    def seekable(self):return True
    def tell(self):return self.position
    def seek(self,offset,whence=0):
        if whence==0:self.position=offset
        elif whence==1:self.position+=offset
        elif whence==2:self.position=self.bundle.nodes[self.name][1]+offset
        return self.position
    def read(self,size=-1):
        available=self.bundle.nodes[self.name][1]-self.position
        size=available if size is None or size<0 else min(size,available)
        data=self.bundle.read(self.name,self.position,size)
        self.position+=len(data)
        return data

class Bundle:
    def stream(self,name):return NodeStream(self,name)
    def __init__(self, path):
        self.path = path
        self.f = open(path, 'rb')
        def unpack(fmt):
            return struct.unpack('>' + fmt, self.f.read(struct.calcsize('>' + fmt)))[0]
        def string():
            data = bytearray()
            while (b := self.f.read(1)) != b'\0':
                if not b: raise EOFError(path)
                data.extend(b)
            return data.decode('utf8')
        if string() != 'UnityFS': raise ValueError('Only UnityFS is supported')
        version = unpack('I'); string(); string()
        total = unpack('q'); compressed = unpack('I'); raw_info = unpack('I'); flags = unpack('I')
        if version >= 7: self.f.seek((self.f.tell()+15)//16*16)
        start = self.f.tell()
        if flags & 128: self.f.seek(total-compressed)
        info = self.decompress(self.f.read(compressed), flags & 63, raw_info)
        self.f.seek(start if flags & 128 else self.f.tell())
        if flags & 512: self.f.seek((self.f.tell()+15)//16*16)
        data_start = self.f.tell()
        p = 16
        def read(fmt):
            nonlocal p
            size = struct.calcsize('>' + fmt)
            value = struct.unpack_from('>' + fmt, info, p)
            p += size
            return value
        count, = read('i')
        self.blocks, self.starts = [], []
        physical, logical = data_start, 0
        for _ in range(count):
            raw, stored, compression = read('IIH')
            self.starts.append(logical)
            self.blocks.append((physical, stored, raw, compression & 63))
            physical += stored; logical += raw
        count, = read('i')
        self.nodes = {}
        for _ in range(count):
            offset, size, _flags = read('qqI')
            end = info.index(b'\0',p)
            name = info[p:end].decode('utf8'); p = end + 1
            self.nodes[name] = (offset,size)

    @staticmethod
    def decompress(data, mode, raw_size=None):
        if mode == 0: return data
        if mode in (2,3): return lz4.block.decompress(data, uncompressed_size=raw_size or len(data)*300)
        if mode == 1:
            from UnityPy.helpers.CompressionHelper import decompress_lzma
            return decompress_lzma(data)
        raise ValueError(f'Compression {mode} unsupported')

    @lru_cache(maxsize=16)
    def block(self, index):
        offset, size, raw, mode = self.blocks[index]
        self.f.seek(offset)
        return self.decompress(self.f.read(size),mode,raw)

    def read(self, name, offset=0, size=None):
        base, length = self.nodes[name]
        if size is None: size = length-offset
        if offset < 0 or offset+size > length: raise ValueError('Read outside UnityFS node')
        position = base+offset
        chunks = []
        while size:
            index = bisect_right(self.starts,position)-1
            local = position-self.starts[index]
            physical, stored, raw, mode = self.blocks[index]
            take = min(size,raw-local)
            if take <= 0: raise EOFError(name)
            if mode == 0:
                self.f.seek(physical+local)
                chunks.append(self.f.read(take))
            else:
                chunks.append(self.block(index)[local:local+take])
            position += take; size -= take
        return b''.join(chunks)

    def close(self):
        self.block.cache_clear()
        self.f.close()
