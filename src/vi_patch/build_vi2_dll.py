#!/usr/bin/env python3
"""
Patches MaomaoQWQ's version.dll by appending a position-independent .vi2 section
that adds a real non-destructive "Tiếng Việt" (vi) language option to Drunken
Goddess Reflux and defaults fresh installs to Vietnamese while preserving all
original languages cleanly.
"""
import os
import struct
import subprocess
import tempfile

BASE_DIR = "/home/hn/.gemini/antigravity/scratch/drunken-goddess-android"
SRC_DLL = os.path.join(BASE_DIR, "vh_patch/extracted/PUKEY_GODDESS_SHOT_TRICK/Binaries/Win64/version.dll")
OUT_DLL = os.path.join(BASE_DIR, "vh_patch/version_vi2.dll")

VI2_RVA = 0xC4000  # Next 0x1000-aligned RVA after .vi (va=0xa3000, vsz=0x20d68)

# Verify UTF-16LE string lengths
STR_VI = "vi"
STR_TIENG_VIET = "Tiếng Việt"
STR_VIETNAMESE = "vietnamese"
assert len(STR_TIENG_VIET.encode("utf-16le")) // 2 == 10


def utf16_asm_bytes(s: str) -> str:
    raw = (s + "\0").encode("utf-16le")
    return ".byte " + ", ".join(f"0x{b:02x}" for b in raw)


ASM_SRC = f"""
.intel_syntax noprefix
.text

# External symbols inside version.dll (linked via --defsym at exact RVAs)
# dll_hook_install = 0x18e0
# dll_hook2_body   = 0x1b10
# dll_init_epilog  = 0x17dd
# dll_exe_base     = 0x7a1d0
# dll_orig_p5      = 0x7a1f8

# ----------------------------------------------------------------------------
# int is_vietnamese_active()
# Returns 1 in eax if UE5 FInternationalization::CurrentLanguage starts with "vi", else 0.
# ----------------------------------------------------------------------------
.globl is_vietnamese_active
is_vietnamese_active:
    push rbx
    push rsi
    push rdi
    sub rsp, 0x20

    mov rbx, qword ptr [rip + dll_exe_base]
    test rbx, rbx
    jz .L_ret_zero

    # Read FInternationalization* static singleton directly (no lazy-init / re-entrancy)
    mov rax, qword ptr [rbx + 0x880e150]
    test rax, rax
    jz .L_ret_zero

    mov rsi, qword ptr [rax + 0x28]   # FCulture* CurrentLanguage
    mov rdi, qword ptr [rax + 0x30]   # FSharedReferencer controller
    test rsi, rsi
    jz .L_ret_zero

    test rdi, rdi
    jz .L_no_addref
    lock inc dword ptr [rdi + 8]
.L_no_addref:
    mov rcx, rsi
    lea rax, [rbx + 0x11c7a80]        # FCulture::GetName(FCulture*) -> const FString*
    call rax

    xor esi, esi                      # result = 0
    test rax, rax
    jz .L_release
    cmp dword ptr [rax + 8], 3        # at least "vi\\0" (3 wchar_t)
    jl .L_release
    mov rcx, qword ptr [rax]
    test rcx, rcx
    jz .L_release

    movzx edx, word ptr [rcx]
    or edx, 0x20
    cmp edx, 0x76                     # 'v'
    jne .L_release
    movzx edx, word ptr [rcx + 2]
    or edx, 0x20
    cmp edx, 0x69                     # 'i'
    jne .L_release
    movzx edx, word ptr [rcx + 4]
    test edx, edx                     # '\\0'
    jz .L_is_vi
    cmp edx, 0x2d                     # '-'
    je .L_is_vi
    cmp edx, 0x5f                     # '_'
    jne .L_release
.L_is_vi:
    mov esi, 1

.L_release:
    test rdi, rdi
    jz .L_ret_res
    mov rcx, rdi
    lea rax, [rbx + 0x1151460]        # SharedRef Release
    call rax

.L_ret_res:
    mov eax, esi
    add rsp, 0x20
    pop rdi
    pop rsi
    pop rbx
    ret

.L_ret_zero:
    xor eax, eax
    add rsp, 0x20
    pop rdi
    pop rsi
    pop rbx
    ret

# ----------------------------------------------------------------------------
# hook2_gate(rcx, rdx, r8b)
# Gates MaomaoQWQ Hook 2 (P5 = FTextData_StringTableEntry::GetDisplayString)
# so Vietnamese translation applies ONLY when active culture is "vi".
# ----------------------------------------------------------------------------
.globl hook2_gate
hook2_gate:
    sub rsp, 0x48
    mov qword ptr [rsp + 0x20], rcx
    mov qword ptr [rsp + 0x28], rdx
    mov qword ptr [rsp + 0x30], r8
    mov qword ptr [rsp + 0x38], r9

    call is_vietnamese_active

    mov rcx, qword ptr [rsp + 0x20]
    mov rdx, qword ptr [rsp + 0x28]
    mov r8,  qword ptr [rsp + 0x30]
    mov r9,  qword ptr [rsp + 0x38]
    add rsp, 0x48

    test eax, eax
    jnz .L_run_vi_hook2
    jmp qword ptr [rip + dll_orig_p5]
.L_run_vi_hook2:
    jmp dll_hook2_body

# ----------------------------------------------------------------------------
# void ensure_vi_language_added()
# Appends {{ L"vi", FText(L"Tiếng Việt"), L"vietnamese" }} once into
# Settings CDO->SupportedLanguages (CDO + 0x1e0, elem size 0x30).
# ----------------------------------------------------------------------------
.globl ensure_vi_language_added
ensure_vi_language_added:
    cmp byte ptr [rip + vi_added_flag], 0
    jne .L_fast_ret

    push rbx
    push rsi
    push rdi
    push r12
    push r13
    sub rsp, 0x40

    mov rbx, qword ptr [rip + dll_exe_base]
    test rbx, rbx
    jz .L_ens_done

    xor ecx, ecx
    lea rax, [rbx + 0x4ce9540]        # GetSettingsClass(0)
    call rax
    test rax, rax
    jz .L_ens_done

    mov r12, rax
    mov rsi, qword ptr [r12 + 0x118]  # CDO
    test rsi, rsi
    jnz .L_have_cdo
    mov rcx, r12
    lea rax, [rbx + 0x13ed690]        # UClass::GetDefaultObject
    call rax
    mov rsi, qword ptr [r12 + 0x118]
    test rsi, rsi
    jz .L_ens_done

.L_have_cdo:
    # Wait until CDO->SupportedLanguages has been populated by UE5
    mov edi, dword ptr [rsi + 0x1e8]
    test edi, edi
    jle .L_ens_done

    # Atomic once-guard
    mov al, 1
    xchg byte ptr [rip + vi_added_flag], al
    test al, al
    jnz .L_ens_done

    # Re-read Num and check capacity
    mov edi, dword ptr [rsi + 0x1e8]
    cmp edi, dword ptr [rsi + 0x1ec]
    jl .L_has_cap

    mov ecx, 0x0830                   # align=8, elem_size=0x30 (48 bytes)
    lea rdx, [rsi + 0x1e0]            # &TArray<FLanguageEntry>
    lea r8,  [rsi + 0x1ec]            # &TArray::ArrayMax
    lea rax, [rbx + 0x113f280]        # TArray::ResizeGrow
    call rax

.L_has_cap:
    mov r13, qword ptr [rsi + 0x1e0]
    test r13, r13
    jz .L_ens_done

    # entry = Data + Num * 0x30
    movsxd rax, edi
    lea rcx, [rax + rax*2]
    shl rcx, 4
    add r13, rcx

    # Zero-init 48 bytes
    xor eax, eax
    mov qword ptr [r13 + 0x00], rax
    mov qword ptr [r13 + 0x08], rax
    mov qword ptr [r13 + 0x10], rax
    mov qword ptr [r13 + 0x18], rax
    mov qword ptr [r13 + 0x20], rax
    mov qword ptr [r13 + 0x28], rax

    # entry->CultureName = FString(L"vi")
    mov rcx, r13
    lea rdx, [rip + str_vi]
    lea rax, [rbx + 0x115eb30]
    call rax

    # entry->DisplayName = FText::FromStringView(L"Tiếng Việt", 10)
    lea rax, [rip + str_tieng_viet]
    mov qword ptr [rsp + 0x20], rax
    mov qword ptr [rsp + 0x28], 10
    lea rcx, [r13 + 0x10]
    lea rdx, [rsp + 0x20]
    lea rax, [rbx + 0x11ef820]
    call rax

    # entry->SteamLanguage = FString(L"vietnamese")
    lea rcx, [r13 + 0x20]
    lea rdx, [rip + str_vietnamese]
    lea rax, [rbx + 0x115eb30]
    call rax

    # SupportedLanguages.Num = edi + 1
    inc edi
    mov dword ptr [rsi + 0x1e8], edi

.L_ens_done:
    add rsp, 0x40
    pop r13
    pop r12
    pop rdi
    pop rsi
    pop rbx
.L_fast_ret:
    ret

# ----------------------------------------------------------------------------
# hook_GetSupportedCultures(TArray<FString>* out)
# ----------------------------------------------------------------------------
.globl hook_GetSupportedCultures
hook_GetSupportedCultures:
    sub rsp, 0x38
    mov qword ptr [rsp + 0x20], rcx
    mov qword ptr [rsp + 0x28], rdx
    call ensure_vi_language_added
    mov rcx, qword ptr [rsp + 0x20]
    mov rdx, qword ptr [rsp + 0x28]
    add rsp, 0x38
    jmp qword ptr [rip + orig_GetSupportedCultures]

# ----------------------------------------------------------------------------
# hook_BuildLanguageButtons(UBCS_SettingLanguage* this)
# ----------------------------------------------------------------------------
.globl hook_BuildLanguageButtons
hook_BuildLanguageButtons:
    sub rsp, 0x38
    mov qword ptr [rsp + 0x20], rcx
    mov qword ptr [rsp + 0x28], rdx
    call ensure_vi_language_added
    mov rcx, qword ptr [rsp + 0x20]
    mov rdx, qword ptr [rsp + 0x28]
    add rsp, 0x38
    jmp qword ptr [rip + orig_BuildLanguageButtons]

# ----------------------------------------------------------------------------
# hook_ResolveInitialLanguage(void* this, FString* out) -> FString*
# Makes "vi" the default language on fresh installs (no SystemData.sav).
# ----------------------------------------------------------------------------
.globl hook_ResolveInitialLanguage
hook_ResolveInitialLanguage:
    push rbx
    sub rsp, 0x30
    mov rbx, rdx

    call ensure_vi_language_added

    mov rcx, rbx
    lea rdx, [rip + str_vi]
    mov rax, qword ptr [rip + dll_exe_base]
    lea rax, [rax + 0x115eb30]        # FString::FString(const wchar_t*)
    call rax

    mov rax, rbx
    add rsp, 0x30
    pop rbx
    ret

# ----------------------------------------------------------------------------
# void patch_iat_slot(void** slot_rcx, void* new_fn_rdx, void** orig_out_r8)
# Safely swaps a single PE IAT entry using VirtualProtect.
# ----------------------------------------------------------------------------
.globl patch_iat_slot
patch_iat_slot:
    push rbx
    push rsi
    push rdi
    sub rsp, 0x30                     # entry rsp%16==8 -> 3 pushes -> 0 -> sub 0x30 -> 0

    mov rbx, rcx                      # slot
    mov rsi, rdx                      # new_fn
    mov rdi, r8                       # orig_out

    mov rax, qword ptr [rbx]
    test rax, rax
    jz .L_iat_done
    cmp rax, rsi
    je .L_iat_done
    mov qword ptr [rdi], rax

    mov rcx, rbx                      # lpAddress
    mov edx, 8                        # dwSize
    mov r8d, 4                        # PAGE_READWRITE
    lea r9, [rsp + 0x20]              # &oldProtect
    call qword ptr [rip + iat_VirtualProtect]
    test eax, eax
    jz .L_iat_done

    mov qword ptr [rbx], rsi

    mov rcx, rbx
    mov edx, 8
    mov r8d, dword ptr [rsp + 0x20]
    lea r9, [rsp + 0x24]
    call qword ptr [rip + iat_VirtualProtect]

.L_iat_done:
    add rsp, 0x30
    pop rdi
    pop rsi
    pop rbx
    ret

# ----------------------------------------------------------------------------
# void notify_cursor_state()
# Sends 2-byte UDP packet [0x7e, is_free] to 127.0.0.1:7947 (WinHandler)
# ONLY when effective cursor-free state changes.
# is_free = (cursor_shown != 0 && cursor_nonnull != 0 && cursor_tiny_clip == 0)
# ----------------------------------------------------------------------------
.globl notify_cursor_state
notify_cursor_state:
    xor eax, eax
    cmp byte ptr [rip + cursor_shown], 0
    je .L_ncs_cmp
    cmp byte ptr [rip + cursor_nonnull], 0
    je .L_ncs_cmp
    cmp byte ptr [rip + cursor_tiny_clip], 0
    jne .L_ncs_cmp
    mov al, 1

.L_ncs_cmp:
    cmp al, byte ptr [rip + last_sent_free]
    je .L_ncs_fast_ret

    push rbx
    push rsi
    sub rsp, 0x58                     # entry rsp%16==8 -> 2 pushes -> 8 -> sub 0x58 -> 0

    mov bl, al                        # desired is_free

    mov rax, qword ptr [rip + udp_sock]
    test rax, rax
    jnz .L_ncs_have_sock

    # Lazy-init WinSock UDP socket
    lea rcx, [rip + str_ws2_32]
    call qword ptr [rip + iat_LoadLibraryW]
    test rax, rax
    jz .L_ncs_done
    mov rsi, rax

    mov rcx, rsi
    lea rdx, [rip + str_socket]
    call qword ptr [rip + iat_GetProcAddress]
    test rax, rax
    jz .L_ncs_done
    mov qword ptr [rip + fn_socket], rax

    mov rcx, rsi
    lea rdx, [rip + str_sendto]
    call qword ptr [rip + iat_GetProcAddress]
    test rax, rax
    jz .L_ncs_done
    mov qword ptr [rip + fn_sendto], rax

    mov ecx, 2                        # AF_INET
    mov edx, 2                        # SOCK_DGRAM
    mov r8d, 17                       # IPPROTO_UDP
    call qword ptr [rip + fn_socket]
    cmp rax, -1
    jne .L_ncs_store_sock

    # WSAStartup(0x0202, &wsaData) then retry socket()
    mov rcx, rsi
    lea rdx, [rip + str_wsastartup]
    call qword ptr [rip + iat_GetProcAddress]
    test rax, rax
    jz .L_ncs_done
    sub rsp, 0x200
    mov ecx, 0x0202
    lea rdx, [rsp + 0x20]
    call rax
    add rsp, 0x200

    mov ecx, 2
    mov edx, 2
    mov r8d, 17
    call qword ptr [rip + fn_socket]
    cmp rax, -1
    je .L_ncs_done

.L_ncs_store_sock:
    mov qword ptr [rip + udp_sock], rax

.L_ncs_have_sock:
    mov byte ptr [rip + last_sent_free], bl

    # 2-byte payload at [rsp + 0x30]: [0x7e, is_free]
    mov byte ptr [rsp + 0x30], 0x7e
    mov byte ptr [rsp + 0x31], bl

    # sockaddr_in at [rsp + 0x38]: AF_INET(2), htons(7947)=0x0b1f, 127.0.0.1=0x0100007f
    mov word ptr [rsp + 0x38], 2
    mov word ptr [rsp + 0x3a], 0x0b1f
    mov dword ptr [rsp + 0x3c], 0x0100007f
    mov qword ptr [rsp + 0x40], 0

    mov rcx, qword ptr [rip + udp_sock]
    lea rdx, [rsp + 0x30]
    mov r8d, 2
    xor r9d, r9d
    lea rax, [rsp + 0x38]
    mov qword ptr [rsp + 0x20], rax
    mov dword ptr [rsp + 0x28], 16
    call qword ptr [rip + fn_sendto]

.L_ncs_done:
    add rsp, 0x58
    pop rsi
    pop rbx
.L_ncs_fast_ret:
    ret

# ----------------------------------------------------------------------------
# IAT hooks on USER32!ShowCursor, USER32!SetCursor, USER32!ClipCursor
# ----------------------------------------------------------------------------
.globl hook_ShowCursor
hook_ShowCursor:
    push rbx
    sub rsp, 0x20                     # rsp%16==0
    call qword ptr [rip + orig_ShowCursor]
    mov ebx, eax
    test eax, eax
    setns al
    mov byte ptr [rip + cursor_shown], al
    call notify_cursor_state
    mov eax, ebx
    add rsp, 0x20
    pop rbx
    ret

.globl hook_SetCursor
hook_SetCursor:
    push rbx
    sub rsp, 0x20                     # rsp%16==0
    test rcx, rcx
    setne al
    mov byte ptr [rip + cursor_nonnull], al
    call qword ptr [rip + orig_SetCursor]
    mov rbx, rax
    call notify_cursor_state
    mov rax, rbx
    add rsp, 0x20
    pop rbx
    ret

.globl hook_ClipCursor
hook_ClipCursor:
    push rbx
    push rsi
    sub rsp, 0x28                     # rsp%16==8 -> 2 pushes -> 8 -> sub 0x28 -> 0
    mov rsi, rcx
    call qword ptr [rip + orig_ClipCursor]
    mov ebx, eax
    test eax, eax
    jz .L_clip_ret

    xor eax, eax                      # tiny_clip = 0
    test rsi, rsi
    jz .L_clip_store
    mov edx, dword ptr [rsi + 8]      # right
    sub edx, dword ptr [rsi + 0]      # width = right - left
    mov ecx, dword ptr [rsi + 12]     # bottom
    sub ecx, dword ptr [rsi + 4]      # height = bottom - top
    cmp edx, 16
    jle .L_clip_is_tiny
    cmp ecx, 16
    jg .L_clip_store
.L_clip_is_tiny:
    mov al, 1
.L_clip_store:
    mov byte ptr [rip + cursor_tiny_clip], al
    call notify_cursor_state

.L_clip_ret:
    mov eax, ebx
    add rsp, 0x28
    pop rsi
    pop rbx
    ret

# ----------------------------------------------------------------------------
# install_extra_hooks (jumped from version.dll 0x17d8, stack already aligned)
# ----------------------------------------------------------------------------
.globl install_extra_hooks
install_extra_hooks:
    cmp qword ptr [rip + dll_orig_p5], 0
    je .L_inst_exit
    mov al, 1
    xchg byte ptr [rip + hooks_installed_flag], al
    test al, al
    jnz .L_inst_exit
    mov r15, qword ptr [rip + dll_exe_base]
    test r15, r15
    jz .L_inst_exit

    # Hook GetSupportedCultures (exe+0x4dbc980, 15 bytes)
    lea rcx, [r15 + 0x4dbc980]
    mov edx, 15
    lea r8, [rip + hook_GetSupportedCultures]
    call dll_hook_install
    mov qword ptr [rip + orig_GetSupportedCultures], rax

    # Hook BuildLanguageButtons (exe+0x4e46250, 18 bytes)
    lea rcx, [r15 + 0x4e46250]
    mov edx, 18
    lea r8, [rip + hook_BuildLanguageButtons]
    call dll_hook_install
    mov qword ptr [rip + orig_BuildLanguageButtons], rax

    # Hook ResolveInitialLanguage (exe+0x4dbb310, 16 bytes)
    lea rcx, [r15 + 0x4dbb310]
    mov edx, 16
    lea r8, [rip + hook_ResolveInitialLanguage]
    call dll_hook_install
    mov qword ptr [rip + orig_ResolveInitialLanguage], rax

    # Initialize cursor state defaults (free/visible at boot) and IAT-hook USER32 cursor APIs
    mov byte ptr [rip + cursor_shown], 1
    mov byte ptr [rip + cursor_nonnull], 1
    mov byte ptr [rip + cursor_tiny_clip], 0
    mov byte ptr [rip + last_sent_free], 0xff

    lea rcx, [r15 + 0x68edff8]        # USER32!ClipCursor IAT
    lea rdx, [rip + hook_ClipCursor]
    lea r8,  [rip + orig_ClipCursor]
    call patch_iat_slot

    lea rcx, [r15 + 0x68ee1d8]        # USER32!ShowCursor IAT
    lea rdx, [rip + hook_ShowCursor]
    lea r8,  [rip + orig_ShowCursor]
    call patch_iat_slot

    lea rcx, [r15 + 0x68ee1e8]        # USER32!SetCursor IAT
    lea rdx, [rip + hook_SetCursor]
    lea r8,  [rip + orig_SetCursor]
    call patch_iat_slot

.L_inst_exit:
    mov eax, 1
    jmp dll_init_epilog

# ----------------------------------------------------------------------------
# Read-only literals in .vi2 (writable globals live in .data at 0x7af00+)
# ----------------------------------------------------------------------------
    .balign 2
str_vi:
    {utf16_asm_bytes(STR_VI)}
    .balign 2
str_tieng_viet:
    {utf16_asm_bytes(STR_TIENG_VIET)}
    .balign 2
str_vietnamese:
    {utf16_asm_bytes(STR_VIETNAMESE)}
    .balign 2
str_ws2_32:
    {utf16_asm_bytes("ws2_32.dll")}
str_socket:
    .asciz "socket"
str_sendto:
    .asciz "sendto"
str_wsastartup:
    .asciz "WSAStartup"
"""


def build():
    with tempfile.TemporaryDirectory() as td:
        s_path = os.path.join(td, "vi2.s")
        o_path = os.path.join(td, "vi2.o")
        elf_path = os.path.join(td, "vi2.elf")
        bin_path = os.path.join(td, "vi2.bin")

        with open(s_path, "w") as f:
            f.write(ASM_SRC)

        subprocess.check_call(["as", "--64", "-o", o_path, s_path])
        subprocess.check_call([
            "ld", "-m", "elf_x86_64", "-Ttext", hex(VI2_RVA),
            "--defsym", "dll_hook_install=0x18e0",
            "--defsym", "dll_hook2_body=0x1b10",
            "--defsym", "dll_init_epilog=0x17dd",
            "--defsym", "dll_exe_base=0x7a1d0",
            "--defsym", "dll_orig_p5=0x7a1f8",
            "--defsym", "orig_GetSupportedCultures=0x7af00",
            "--defsym", "orig_BuildLanguageButtons=0x7af08",
            "--defsym", "orig_ResolveInitialLanguage=0x7af10",
            "--defsym", "vi_added_flag=0x7af18",
            "--defsym", "hooks_installed_flag=0x7af19",
            "--defsym", "orig_ClipCursor=0x7af20",
            "--defsym", "orig_ShowCursor=0x7af28",
            "--defsym", "orig_SetCursor=0x7af30",
            "--defsym", "fn_socket=0x7af38",
            "--defsym", "fn_sendto=0x7af40",
            "--defsym", "udp_sock=0x7af48",
            "--defsym", "cursor_shown=0x7af50",
            "--defsym", "cursor_nonnull=0x7af51",
            "--defsym", "cursor_tiny_clip=0x7af52",
            "--defsym", "last_sent_free=0x7af53",
            "--defsym", "iat_GetProcAddress=0x74828",
            "--defsym", "iat_LoadLibraryW=0x74860",
            "--defsym", "iat_VirtualProtect=0x748e0",
            "-o", elf_path, o_path,
        ])
        subprocess.check_call(["objcopy", "-O", "binary", "-j", ".text", elf_path, bin_path])

        # Read symbol RVAs from ELF
        nm_out = subprocess.check_output(["nm", elf_path], text=True)
        syms = {}
        for line in nm_out.splitlines():
            parts = line.split()
            if len(parts) == 3:
                syms[parts[2]] = int(parts[0], 16)
        print("Assembled .vi2 symbols:")
        for k in ["is_vietnamese_active", "hook2_gate", "ensure_vi_language_added",
                  "hook_GetSupportedCultures", "hook_BuildLanguageButtons",
                  "hook_ResolveInitialLanguage", "install_extra_hooks",
                  "str_vi", "str_tieng_viet", "str_vietnamese"]:
            print(f"  {k:28s} = {hex(syms[k])}")

        with open(bin_path, "rb") as f:
            vi2_raw = f.read()
        print(f".vi2 raw size = {len(vi2_raw)} bytes ({hex(len(vi2_raw))})")
        assert len(vi2_raw) <= 0x1000, "Keep .vi2 within 1 page (4096 bytes)"

        # Disassemble linked ELF to sanity-check every instruction
        dis = subprocess.check_output(["objdump", "-d", "-M", "intel", elf_path], text=True)
        with open(os.path.join(BASE_DIR, "vh_patch/vi2_disasm.txt"), "w") as f:
            f.write(dis)

    # Load original version.dll and patch PE
    with open(SRC_DLL, "rb") as f:
        pe = bytearray(f.read())

    e_lfanew = struct.unpack_from("<I", pe, 0x3C)[0]
    num_sec = struct.unpack_from("<H", pe, e_lfanew + 6)[0]
    opt_sz = struct.unpack_from("<H", pe, e_lfanew + 20)[0]
    sec_off = e_lfanew + 24 + opt_sz
    assert num_sec == 15

    # Verify original bytes at the 3 patch sites in .text (va=0x1000, ra=0x400)
    def rva_to_text_off(rva):
        return 0x400 + (rva - 0x1000)

    # 1. Disable Hook 1 (P4 = FText::FromStringTable) install at 0x17a2..0x17bc (27 bytes)
    #    so FText objects retain their StringTable (TableId, Key) for live language switching!
    p1_off = rva_to_text_off(0x17A2)
    assert pe[p1_off:p1_off + 7] == bytes([0x4C, 0x8D, 0x05, 0x07, 0x02, 0x00, 0x00]), "Unexpected bytes at 0x17a2"
    assert pe[p1_off + 20:p1_off + 27] == bytes([0x48, 0x89, 0x05, 0x33, 0x8A, 0x07, 0x00]), "Unexpected bytes at 0x17b6"
    pe[p1_off:p1_off + 27] = b"\x90" * 27

    # 2. Redirect Hook 2 (P5 = GetDisplayString) detour at 0x17bd: lea r8, [rip + disp32] -> hook2_gate
    p2_off = rva_to_text_off(0x17BD)
    assert pe[p2_off:p2_off + 7] == bytes([0x4C, 0x8D, 0x05, 0x4C, 0x03, 0x00, 0x00]), "Unexpected bytes at 0x17bd"
    disp_h2 = syms["hook2_gate"] - (0x17BD + 7)
    struct.pack_into("<i", pe, p2_off + 3, disp_h2)

    # 3. Redirect 0x17d8 (mov eax, 1) -> jmp install_extra_hooks
    p3_off = rva_to_text_off(0x17D8)
    assert pe[p3_off:p3_off + 5] == bytes([0xB8, 0x01, 0x00, 0x00, 0x00]), "Unexpected bytes at 0x17d8"
    disp_inst = syms["install_extra_hooks"] - (0x17D8 + 5)
    pe[p3_off] = 0xE9
    struct.pack_into("<i", pe, p3_off + 1, disp_inst)

    # Append .vi2 section (FileAlignment = 0x200, SectionAlignment = 0x1000)
    raw_aligned = (len(vi2_raw) + 0x1FF) & ~0x1FF
    vi2_padded = vi2_raw + b"\x00" * (raw_aligned - len(vi2_raw))
    vi2_file_off = len(pe)
    assert vi2_file_off % 0x200 == 0
    pe.extend(vi2_padded)

    # Write section header #16 at sec_off + 15*40 (0x3d8..0x400)
    new_sec_hdr_off = sec_off + num_sec * 40
    assert all(b == 0 for b in pe[new_sec_hdr_off:new_sec_hdr_off + 40])
    # Name(8), VirtualSize(4), VirtualAddress(4), SizeOfRawData(4), PointerToRawData(4),
    # PointerToRelocs(4), PointerToLinenums(4), NumRelocs(2), NumLinenums(2), Characteristics(4)
    # Characteristics: CODE | EXECUTE | READ = 0x60000020 (pure r-xp, zero Box64 SMC traps!)
    hdr = struct.pack(
        "<8sIIIIIIHHI",
        b".vi2\x00\x00\x00\x00",
        len(vi2_raw),
        VI2_RVA,
        raw_aligned,
        vi2_file_off,
        0, 0, 0, 0,
        0x60000020,
    )
    pe[new_sec_hdr_off:new_sec_hdr_off + 40] = hdr

    # Extend .data VirtualSize from 0xe70 to 0xfc0 (same 4KB page 0x7a000..0x7b000) for our 0x7af00..0x7af60 BSS globals
    data_sec_off = sec_off + 3 * 40
    assert pe[data_sec_off:data_sec_off + 5] == b".data"
    struct.pack_into("<I", pe, data_sec_off + 8, 0xFC0)

    # Update NumberOfSections (15 -> 16) and SizeOfImage (0xc4000 -> 0xc5000)
    struct.pack_into("<H", pe, e_lfanew + 6, num_sec + 1)
    new_size_of_image = VI2_RVA + 0x1000
    struct.pack_into("<I", pe, e_lfanew + 24 + 56, new_size_of_image)
    # Zero CheckSum field (optional header + 64)
    struct.pack_into("<I", pe, e_lfanew + 24 + 64, 0)

    with open(OUT_DLL, "wb") as f:
        f.write(pe)

    print(f"Wrote patched DLL: {OUT_DLL} ({len(pe)} bytes, SizeOfImage={hex(new_size_of_image)})")


if __name__ == "__main__":
    build()
