$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, [Type]$type) {
	$t = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
	if (-not $t.Wait(4000)) { return $null }
	return $t.Result
}
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType = WindowsRuntime]
$mgrType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]
$propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]
$mgr = Await ($mgrType::RequestAsync()) $mgrType
$stdin = New-Object System.IO.StreamReader([Console]::OpenStandardInput())
$pending = $stdin.ReadLineAsync()
$lastKey = ''
$lastThumb = ''
while ($true) {
	try {
		if ($pending.IsCompleted) {
			$cmd = $pending.Result
			if ($null -eq $cmd) { break }
			$s = $mgr.GetCurrentSession()
			if ($null -ne $s) {
				switch ($cmd.Trim()) {
					'toggle' { $null = Await ($s.TryTogglePlayPauseAsync()) ([bool]) }
					'next' { $null = Await ($s.TrySkipNextAsync()) ([bool]) }
					'prev' { $null = Await ($s.TrySkipPreviousAsync()) ([bool]) }
				}
			}
			$pending = $stdin.ReadLineAsync()
			Start-Sleep -Milliseconds 150
		}
		$s = $mgr.GetCurrentSession()
		if ($null -eq $s) {
			if ($lastKey -ne 'none') { [Console]::Out.WriteLine('{"none":true}'); [Console]::Out.Flush(); $lastKey = 'none' }
		} else {
			$p = Await ($s.TryGetMediaPropertiesAsync()) $propsType
			$info = $s.GetPlaybackInfo()
			$tl = $s.GetTimelineProperties()
			$title = if ($p) { $p.Title } else { '' }
			$artist = if ($p) { $p.Artist } else { '' }
			$key = "$title|$artist|$($s.SourceAppUserModelId)"
			$thumb = ''
			if ($p -and $p.Thumbnail -and $key -ne $lastThumb) {
				try {
					$st = Await ($p.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
					if ($st) {
						$ras = [Windows.Storage.Streams.IRandomAccessStream]
						$size = [uint32]$ras.GetProperty('Size').GetValue($st)
						if ($size -gt 0 -and $size -lt 3000000) {
							$dr = [Windows.Storage.Streams.DataReader]::new($ras.GetMethod('GetInputStreamAt').Invoke($st, @([uint64]0)))
							$null = Await ($dr.LoadAsync($size)) ([uint32])
							$bytes = New-Object byte[] $size
							$dr.ReadBytes($bytes)
							$thumb = [Convert]::ToBase64String($bytes)
						}
					}
				} catch { }
				$lastThumb = $key
			}
			$o = [ordered]@{
				title = $title
				artist = $artist
				app = $s.SourceAppUserModelId
				playing = ($info.PlaybackStatus -eq 'Playing')
				pos = [math]::Round($tl.Position.TotalSeconds, 1)
				dur = [math]::Round(($tl.EndTime - $tl.StartTime).TotalSeconds, 1)
				at = [math]::Round(($tl.LastUpdatedTime.ToUnixTimeMilliseconds()))
				prev = $info.Controls.IsPreviousEnabled
				next = $info.Controls.IsNextEnabled
			}
			if ($thumb) { $o.thumb = $thumb }
			[Console]::Out.WriteLine(($o | ConvertTo-Json -Compress))
			[Console]::Out.Flush()
			$lastKey = $key
		}
	} catch {
		[Console]::Out.WriteLine('{"error":true}')
		[Console]::Out.Flush()
	}
	Start-Sleep -Milliseconds 700
}
