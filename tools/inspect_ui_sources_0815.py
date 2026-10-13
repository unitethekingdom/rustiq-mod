from pathlib import Path
import zipfile
root=Path(__file__).resolve().parents[1];out=root/'build/mc-ui-sources';out.mkdir(exist_ok=True)
jar=next((root/'.gradle/loom-cache').rglob('*clientOnly*sources.jar'))
with zipfile.ZipFile(jar) as z:
 for n in z.namelist():
  if n.endswith('.java') and (n.startswith('net/minecraft/client/gui/screen/') or n.startswith('net/minecraft/client/gui/widget/') or n in ['net/minecraft/client/option/GameOptions.java','net/minecraft/client/MinecraftClient.java']):
   if n.rsplit('/',1)[-1] in ['Screen.java','OptionsScreen.java','GameOptions.java','ConnectScreen.java','DownloadingTerrainScreen.java','LevelLoadingScreen.java','ProgressScreen.java','MessageScreen.java','DisconnectedScreen.java','MultiplayerScreen.java','AddServerScreen.java','DirectConnectScreen.java','ServerEntry.java','MultiplayerServerListWidget.java','ButtonWidget.java','PressableWidget.java','ClickableWidget.java','CyclingButtonWidget.java','TextFieldWidget.java','SliderWidget.java','EntryListWidget.java','OptionSliderWidget.java','KeybindsScreen.java','MouseOptionsScreen.java','ControlsOptionsScreen.java','SplashOverlay.java','MinecraftClient.java']:
    (out/Path(n).name).write_bytes(z.read(n))
print(out)
