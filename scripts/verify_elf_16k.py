"""Verify all packaged ELF PT_LOAD segments have 16 KB-compatible alignment."""
import struct
import sys
import zipfile

PAGE = 16384

def check_elf(data):
    if data[:4] != b'\x7fELF':
        raise ValueError("not an ELF file")
    endian = {1: "<", 2: ">"}[data[5]]
    if data[4] == 2:
        fields = struct.unpack_from(endian + "HHIQQQIHHHHHH", data, 16)
        phoff, phentsize, phnum = fields[4], fields[8], fields[9]
        fmt = endian + "IIQQQQQQ"
        indices = (2, 3, 7)
    elif data[4] == 1:
        fields = struct.unpack_from(endian + "HHIIIIIHHHHHH", data, 16)
        phoff, phentsize, phnum = fields[4], fields[8], fields[9]
        fmt = endian + "IIIIIIII"
        indices = (1, 2, 7)
    else:
        raise ValueError("unknown ELF class")
    count = 0
    for i in range(phnum):
        header = struct.unpack_from(fmt, data, phoff + i * phentsize)
        if header[0] != 1:  # PT_LOAD
            continue
        count += 1
        offset, addr, align = (header[idx] for idx in indices)
        if align < PAGE or (addr - offset) % PAGE:
            raise ValueError(f"PT_LOAD #{i}: alignment {align}, offset/vaddr mismatch")
    if not count:
        raise ValueError("no PT_LOAD segments")

def main(path):
    failures = []
    with zipfile.ZipFile(path) as z:
        libs = [name for name in z.namelist() if name.endswith(".so") and "/lib/" in "/" + name]
        for name in libs:
            try:
                check_elf(z.read(name))
                print("16KB ELF OK:", name)
            except (ValueError, struct.error, IndexError, KeyError) as exc:
                failures.append(f"{name}: {exc}")
    print(f"Checked {len(libs)} native library entries")
    if failures:
        raise SystemExit("\n".join(failures))

if __name__ == "__main__":
    main(sys.argv[1])
