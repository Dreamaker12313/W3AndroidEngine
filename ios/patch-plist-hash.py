import struct, hashlib, sys, os

def patch(bin_path, plist_path):
    plist = open(plist_path, 'rb').read()
    data = bytearray(open(bin_path, 'rb').read())
    magic, _, _, _, ncmds, _, _ = struct.unpack('<IIIIIII', bytes(data[:28]))
    off, cs = 32, None
    for _ in range(ncmds):
        cmd, size = struct.unpack('<II', bytes(data[off:off + 8]))
        if cmd == 0x1d:
            cs = struct.unpack('<II', bytes(data[off + 8:off + 16]))
        off += size
    if cs is None:
        print('  no signature', bin_path); return False
    sig_off, sig_len = cs
    blob = bytes(data[sig_off:sig_off + sig_len])
    _, _, count = struct.unpack('>III', blob[:12])
    patched = 0
    for i in range(count):
        btype, boff = struct.unpack('>II', blob[12 + 8 * i:20 + 8 * i])
        bm, blen = struct.unpack('>II', blob[boff:boff + 8])
        if bm != 0xfade0c02:
            continue
        cd = blob[boff:boff + blen]
        (_, _, _, _, hashOffset, _, nSpecial, nCode, codeLimit, hashSize, hashType,
         _, _, _) = struct.unpack('>IIIIIIIIIBBBBI', cd[:44])
        hfun = hashlib.sha1 if hashType == 1 else hashlib.sha256
        digest = hfun(plist).digest()[:hashSize]
        start = sig_off + boff + hashOffset - hashSize
        data[start:start + hashSize] = digest
        patched += 1
    open(bin_path, 'wb').write(data)
    print('  patched', os.path.basename(bin_path), patched, 'CDs')
    return patched > 0

app = sys.argv[1]
patch(os.path.join(app, os.path.basename(app)[:-4]), os.path.join(app, 'Info.plist'))
fw_dir = os.path.join(app, 'Frameworks')
if os.path.isdir(fw_dir):
    for fw in sorted(os.listdir(fw_dir)):
        d = os.path.join(fw_dir, fw)
        if not os.path.isdir(d):
            continue
        name = fw[:-len('.framework')] if fw.endswith('.framework') else fw
        b = os.path.join(d, name)
        if os.path.isfile(b):
            patch(b, os.path.join(d, 'Info.plist'))
