import { AllCommunityModule, ModuleRegistry, themeQuartz } from 'ag-grid-community'

// AG Grid Community 모듈은 앱 전체에서 한 번만 등록한다.
ModuleRegistry.registerModules([AllCommunityModule])

// ERP 화면용 촘촘한 테마
export const erpGridTheme = themeQuartz.withParams({
  fontFamily: 'inherit',
  fontSize: 13,
  headerFontWeight: 600,
  headerBackgroundColor: '#f1f5f9',
  rowHeight: 34,
  headerHeight: 36,
  spacing: 6,
  accentColor: '#2563eb',
  wrapperBorderRadius: 6,
})
