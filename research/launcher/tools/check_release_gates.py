import re, pathlib,struct,subprocess,collections
p=pathlib.Path('/tmp/launchdiff')
def sy(v,lib='libapp'):
 out=collections.defaultdict(list)
 for l in (p/v/(lib+'.sym')).read_text().splitlines():
  m=re.match(r'\s*\d+:\s+([0-9a-f]+)\s+(\d+)\s+FUNC\s+\S+\s+\S+\s+\S+\s+(.+)',l)
  if m:out[m[3]].append((int(m[1],16),int(m[2])))
 return out
class ELF:
 def __init__(self,path):
  self.b=path.read_bytes(); off=struct.unpack_from('<Q',self.b,32)[0];sz,n=struct.unpack_from('<HH',self.b,54);self.seg=[struct.unpack_from('<IIQQQQQQ',self.b,off+i*sz) for i in range(n)]
 def data(self,a,n):
  for t,fl,o,v,ph,fs,ms,al in self.seg:
   if t==1 and v<=a and a+n<=v+fs:return self.b[o+a-v:o+a-v+n]
  return None
names=['DeviceConfig.supportShowDockBackground','DeviceLevelUtils._isLowRamDevice','DeviceLevelV2.isUltra','DeviceLevelV2.isHighOrAbove','RemoteAnimationManager.isMergeAnimationSupport','SfAnimAgent.isSfAnimSupported','MonochromeController.isSupportMonochrome','GlobalHotseatWindowManager.isFloatingDockDisabled','LandscapeRotationUtils.sfRotationAnimationEnabled','DeviceConfig.supportsStackStyle','HeroFlight.interrupt','MultiSpringNotifier._onSpringValue','RemoteAnimationManager.finishRemoteTransition','PreStartupUtils.isSupportPreStartup','FolmeAnimationDriver._shouldIgnoreStaleAnimationEnd','GestureAnimVelocityTracker.consumeForCloseToHome','GestureAnimVelocityTracker.isEnabled','GestureAnimVelocityTracker.arm','GestureAnimVelocityTracker.onMove','AnimStarter._consumeGestureStartVelocities','GestureAnimRecentsController._shouldWaitAppToAppSettle','GestureAnimRecentsController._tryFinishAppToAppSettle','HotseatThemeBackgroundData.parse','HotseatThemeBackgroundWidget.build','ExactLandingSpringSimulation.x','LauncherBlurGetxController.useLocalDockGlassForRecents']
ss={v:sy(v) for v in ['311','338','1029']};ee={v:ELF(p/v/'libapp.so') for v in ss}
for n in names:
 vals=[ss[v].get(n,[]) for v in ss]; print(n, [[(hex(a),s) for a,s in q] for q in vals], 'identical338', bool(len(vals[1])==len(vals[2])==1 and ee['338'].data(*vals[1][0])==ee['1029'].data(*vals[2][0])))
for n in ['GestureAnimVelocityTracker.isEnabled','GestureAnimVelocityTracker.consumeForCloseToHome','FolmeAnimationDriver._shouldIgnoreStaleAnimationEnd','LandscapeRotationUtils.sfRotationAnimationEnabled','DeviceConfig.supportShowDockBackground','DeviceLevelV2.isUltra','GlobalHotseatWindowManager.isFloatingDockDisabled','GestureAnimRecentsController._shouldWaitAppToAppSettle']:
 a,s=ss['1029'][n][0]; print('\n',n); print(subprocess.check_output(['llvm-objdump','-d',f'--start-address={a}',f'--stop-address={a+s}',str(p/'1029/libapp.so')],text=True)[:11000])
