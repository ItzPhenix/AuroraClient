$ErrorActionPreference = 'Stop'
Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
using System.Threading;

public static class AuroraInput {
    [StructLayout(LayoutKind.Sequential)] public struct POINT { public int X; public int Y; }
    [StructLayout(LayoutKind.Sequential)] public struct RECT { public int L, T, R, B; }
    [StructLayout(LayoutKind.Sequential)] struct MOUSEINPUT { public int dx, dy; public int mouseData; public uint dwFlags, time; public IntPtr extra; }
    [StructLayout(LayoutKind.Sequential)] struct KEYBDINPUT { public ushort wVk, wScan; public uint dwFlags, time; public IntPtr extra; }
    [StructLayout(LayoutKind.Explicit)] struct UNION { [FieldOffset(0)] public MOUSEINPUT mi; [FieldOffset(0)] public KEYBDINPUT ki; }
    [StructLayout(LayoutKind.Sequential)] struct INPUT { public uint type; public UNION u; }
    [StructLayout(LayoutKind.Sequential)] struct CURSORINFO { public int cbSize; public int flags; public IntPtr hCursor; public POINT pt; }
    delegate bool EnumProc(IntPtr h, IntPtr l);

    [DllImport("user32.dll")] static extern uint SendInput(uint n, INPUT[] inputs, int size);
    [DllImport("user32.dll")] static extern bool SetCursorPos(int x, int y);
    [DllImport("user32.dll")] static extern bool GetCursorPos(out POINT p);
    [DllImport("user32.dll")] static extern bool GetCursorInfo(ref CURSORINFO ci);
    [DllImport("user32.dll")] static extern bool EnumWindows(EnumProc cb, IntPtr l);
    [DllImport("user32.dll")] static extern uint GetWindowThreadProcessId(IntPtr h, out uint pid);
    [DllImport("user32.dll")] static extern bool IsWindowVisible(IntPtr h);
    [DllImport("user32.dll")] static extern bool GetClientRect(IntPtr h, out RECT r);
    [DllImport("user32.dll")] static extern bool ClientToScreen(IntPtr h, ref POINT p);
    [DllImport("user32.dll")] static extern bool SetForegroundWindow(IntPtr h);
    [DllImport("user32.dll")] static extern IntPtr GetForegroundWindow();
    [DllImport("user32.dll")] static extern bool BringWindowToTop(IntPtr h);
    [DllImport("user32.dll")] static extern bool ShowWindow(IntPtr h, int cmd);
    [DllImport("user32.dll")] static extern bool IsIconic(IntPtr h);
    [DllImport("user32.dll")] static extern bool AttachThreadInput(uint a, uint b, bool attach);
    [DllImport("kernel32.dll")] static extern uint GetCurrentThreadId();
    [DllImport("user32.dll")] static extern int GetSystemMetrics(int i);
    [DllImport("user32.dll")] static extern IntPtr SetProcessDpiAwarenessContext(IntPtr ctx);

    public static IntPtr Hwnd;

    public static void DpiAware() { try { SetProcessDpiAwarenessContext(new IntPtr(-4)); } catch { } }

    public static IntPtr FindWindow(uint pid) {
        IntPtr found = IntPtr.Zero; long best = 0;
        EnumWindows((h, l) => {
            uint p; GetWindowThreadProcessId(h, out p);
            if (p == pid && IsWindowVisible(h)) {
                RECT r; GetClientRect(h, out r);
                long area = (long)(r.R - r.L) * (r.B - r.T);
                if (area > best) { best = area; found = h; }
            }
            return true;
        }, IntPtr.Zero);
        Hwnd = found;
        return found;
    }

    public static int[] Rect() {
        RECT r; GetClientRect(Hwnd, out r);
        POINT p = new POINT(); ClientToScreen(Hwnd, ref p);
        return new int[] { p.X, p.Y, r.R - r.L, r.B - r.T };
    }

    public static bool Focus() {
        if (IsIconic(Hwnd)) ShowWindow(Hwnd, 9);
        uint dummy;
        uint fgThread = GetWindowThreadProcessId(GetForegroundWindow(), out dummy);
        uint me = GetCurrentThreadId();
        Key(0x12, 0x38, false); Key(0x12, 0x38, true);
        if (fgThread != me) AttachThreadInput(me, fgThread, true);
        BringWindowToTop(Hwnd);
        SetForegroundWindow(Hwnd);
        if (fgThread != me) AttachThreadInput(me, fgThread, false);
        Thread.Sleep(150);
        return GetForegroundWindow() == Hwnd;
    }

    public static bool IsForeground() { return GetForegroundWindow() == Hwnd; }

    static void Send(INPUT i) { SendInput(1, new INPUT[] { i }, Marshal.SizeOf(typeof(INPUT))); }

    static void Mouse(uint flags, int data, int dx, int dy) {
        INPUT i = new INPUT(); i.type = 0;
        i.u.mi.dwFlags = flags; i.u.mi.mouseData = data; i.u.mi.dx = dx; i.u.mi.dy = dy;
        Send(i);
    }

    public static void Move(int x, int y) {
        int vx = GetSystemMetrics(76), vy = GetSystemMetrics(77), vw = GetSystemMetrics(78), vh = GetSystemMetrics(79);
        int nx = (int)Math.Round((x - vx) * 65535.0 / Math.Max(1, vw - 1));
        int ny = (int)Math.Round((y - vy) * 65535.0 / Math.Max(1, vh - 1));
        Mouse(0x0001 | 0x8000 | 0x4000, 0, nx, ny);
        SetCursorPos(x, y);
    }

    public static void Button(string which) {
        uint f = which == "down" ? 0x0002u : which == "up" ? 0x0004u : which == "rdown" ? 0x0008u : 0x0010u;
        Mouse(f, 0, 0, 0);
    }

    public static void Wheel(int notches) { Mouse(0x0800, notches * 120, 0, 0); }

    public static void Key(ushort vk, ushort scan, bool up) {
        INPUT i = new INPUT(); i.type = 1;
        i.u.ki.wVk = vk; i.u.ki.wScan = scan; i.u.ki.dwFlags = up ? 0x0002u : 0u;
        Send(i);
    }

    public static string Cursor() {
        CURSORINFO ci = new CURSORINFO(); ci.cbSize = Marshal.SizeOf(typeof(CURSORINFO));
        GetCursorInfo(ref ci);
        POINT p; GetCursorPos(out p);
        return p.X + " " + p.Y + " " + ((ci.flags & 1) != 0 ? 1 : 0);
    }
}
'@
[AuroraInput]::DpiAware()
[Console]::Out.WriteLine('READY')
while ($true) {
    $line = [Console]::In.ReadLine()
    if ($null -eq $line) { break }
    $p = $line.Trim() -split '\s+'
    try {
        switch ($p[0]) {
            'window' { $h = [AuroraInput]::FindWindow([uint32]$p[1]); [Console]::Out.WriteLine("OK $([int64]$h)") }
            'rect' { [Console]::Out.WriteLine('OK ' + ([AuroraInput]::Rect() -join ' ')) }
            'focus' { [Console]::Out.WriteLine('OK ' + [int][AuroraInput]::Focus()) }
            'fg' { [Console]::Out.WriteLine('OK ' + [int][AuroraInput]::IsForeground()) }
            'move' { [AuroraInput]::Move([int]$p[1], [int]$p[2]); [Console]::Out.WriteLine('OK') }
            { $_ -in 'down', 'up', 'rdown', 'rup' } { [AuroraInput]::Button($p[0]); [Console]::Out.WriteLine('OK') }
            'wheel' { [AuroraInput]::Wheel([int]$p[1]); [Console]::Out.WriteLine('OK') }
            'key' {
                [AuroraInput]::Key([uint16]$p[1], [uint16]$p[2], $false); Start-Sleep -Milliseconds 60
                [AuroraInput]::Key([uint16]$p[1], [uint16]$p[2], $true); [Console]::Out.WriteLine('OK')
            }
            'cursor' { [Console]::Out.WriteLine('OK ' + [AuroraInput]::Cursor()) }
            'quit' { [Console]::Out.WriteLine('OK'); exit 0 }
            default { [Console]::Out.WriteLine("ERR unbekannt: $($p[0])") }
        }
    } catch {
        [Console]::Out.WriteLine("ERR $($_.Exception.Message)")
    }
}
