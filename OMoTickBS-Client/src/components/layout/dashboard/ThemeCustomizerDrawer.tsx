import { Drawer } from 'antd'
import {
  Sun,
  Moon,
  Monitor,
  Palette,
  Minimize2,
  Rows,
  Maximize2,
  Sidebar,
  PanelTop,
  Layout,
  Expand,
  Box
} from 'lucide-react'
import { useUiStore } from '@/store/ui.store'

interface ThemeCustomizerDrawerProps {
  open: boolean
  onClose: () => void
}

const COLORS = [
  { id: 'blue', name: 'Xanh dương', color: 'text-blue-500', hex: '#3b82f6' },
  { id: 'purple', name: 'Tím', color: 'text-purple-500', hex: '#a855f7' },
  { id: 'green', name: 'Xanh lá', color: 'text-green-500', hex: '#22c55e' },
  { id: 'orange', name: 'Cam', color: 'text-orange-500', hex: '#f97316' },
  { id: 'red', name: 'Đỏ', color: 'text-red-500', hex: '#ef4444' },
  {
    id: 'default',
    name: 'Glacier',
    color: 'text-[#0ea5e9] dark:text-[#00f2fe]',
    hex: '#0ea5e9'
  }
] as const

export function ThemeCustomizerDrawer({
  open,
  onClose
}: ThemeCustomizerDrawerProps) {
  const {
    theme,
    primaryColor,
    density,
    layout,
    container,
    language,
    setTheme,
    setPrimaryColor,
    setDensity,
    setLayout,
    setContainer,
    setLanguage,
    resetUiSettings
  } = useUiStore()

  // Hàm xử lý của nút reset default
  const handleReset = () => {
    resetUiSettings()
  }

  return (
    <Drawer
      title={
        <span className='text-base font-bold text-text'>
          Cấu hình Theme & Layout
        </span>
      }
      placement='right'
      onClose={onClose}
      open={open}
      size={360}
    >
      <div className='space-y-6 text-sm'>
        {/* 1. Theme */}
        <div>
          <h4 className='font-bold text-text-muted mb-2.5 uppercase text-xs tracking-wider'>
            Giao diện (Theme)
          </h4>
          <div className='grid grid-cols-3 gap-2'>
            {(['light', 'dark', 'system'] as const).map((t) => (
              <button
                key={t}
                onClick={() => setTheme(t)}
                className={`flex flex-col items-center justify-center p-2.5 rounded-sm border text-xs font-semibold capitalize transition-all ${
                  theme === t
                    ? 'border-text-muted text-text font-bold shadow-xs'
                    : 'border-border text-text-muted hover:bg-bg-subtle cursor-pointer'
                }`}
              >
                <div className='mb-1.5 flex justify-center items-center'>
                  {t === 'light' ? (
                    <Sun size={18} />
                  ) : t === 'dark' ? (
                    <Moon size={18} />
                  ) : (
                    <Monitor size={18} />
                  )}
                </div>
                {t === 'light' ? 'Sáng' : t === 'dark' ? 'Tối' : 'Hệ thống'}
              </button>
            ))}
          </div>
        </div>

        {/* 2. Color Presets */}
        <div>
          <h4 className='font-bold text-text-muted mb-2.5 uppercase text-xs tracking-wider'>
            Màu sắc chủ đạo
          </h4>
          <div className='grid grid-cols-3 gap-2'>
            {COLORS.map((c) => (
              <button
                key={c.id}
                onClick={() => setPrimaryColor(c.id)}
                className={`flex flex-col items-center justify-center p-2.5 rounded-sm border transition-all ${
                  primaryColor === c.id
                    ? 'border-text-muted  text-text font-bold shadow-xs'
                    : 'border-border text-text-muted hover:bg-bg-subtle cursor-pointer'
                }`}
              >
                <Palette size={18} className={`${c.color} mb-1.5`} />
                <span className='text-xs truncate max-w-full'>{c.name}</span>
              </button>
            ))}
          </div>
        </div>

        {/* 3. Density */}
        <div>
          <h4 className='font-bold text-text-muted mb-2.5 uppercase text-xs tracking-wider'>
            Mật độ hiển thị (Density)
          </h4>
          <div className='grid grid-cols-3 gap-2'>
            {(['compact', 'comfortable', 'spacious'] as const).map((d) => (
              <button
                key={d}
                onClick={() => setDensity(d)}
                className={`py-2 px-1.5 rounded-sm border text-xs font-semibold capitalize transition-all ${
                  density === d
                    ? 'border-text-muted text-text font-bold shadow-xs'
                    : 'border-border text-text-muted hover:bg-bg-subtle cursor-pointer'
                }`}
              >
                <div className='mb-1.5 flex justify-center items-center'>
                  {d === 'compact' ? (
                    <Minimize2 size={16} />
                  ) : d === 'comfortable' ? (
                    <Rows size={16} />
                  ) : (
                    <Maximize2 size={16} />
                  )}
                </div>
                <span>
                  {d === 'compact'
                    ? 'Khít'
                    : d === 'comfortable'
                      ? 'Vừa vặn'
                      : 'Rộng rãi'}
                </span>
              </button>
            ))}
          </div>
        </div>

        {/* 4. Layout Option */}
        <div>
          <h4 className='font-bold text-text-muted mb-2.5 uppercase text-xs tracking-wider'>
            Bố cục chính (Layout)
          </h4>
          <div className='grid grid-cols-3 gap-2'>
            {(['vertical', 'horizontal', 'mixed'] as const).map((l) => (
              <button
                key={l}
                onClick={() => setLayout(l)}
                className={`py-2 px-1.5 rounded-sm border text-xs font-semibold capitalize transition-all ${
                  layout === l
                    ? 'border-text-muted text-text font-bold shadow-xs'
                    : 'border-border text-text-muted hover:bg-bg-subtle cursor-pointer'
                }`}
              >
                <div className='mb-1.5 flex justify-center items-center'>
                  {l === 'vertical' ? (
                    <Sidebar size={16} />
                  ) : l === 'horizontal' ? (
                    <PanelTop size={16} />
                  ) : (
                    <Layout size={16} />
                  )}
                </div>
                <span>
                  {l === 'vertical'
                    ? 'Dọc'
                    : l === 'horizontal'
                      ? 'Ngang'
                      : 'Hỗn hợp'}
                </span>
              </button>
            ))}
          </div>
        </div>

        {/* 5. Container Option */}
        <div>
          <h4 className='font-bold text-text-muted mb-2.5 uppercase text-xs tracking-wider'>
            Khung chứa (Container)
          </h4>
          <div className='grid grid-cols-2 gap-2'>
            {(['fluid', 'boxed'] as const).map((c) => (
              <button
                key={c}
                onClick={() => setContainer(c)}
                className={`py-2 px-1.5 rounded-sm border text-xs font-semibold capitalize transition-all ${
                  container === c
                    ? 'border-text-muted text-text font-bold shadow-xs'
                    : 'border-border text-text-muted hover:bg-bg-subtle cursor-pointer'
                }`}
              >
                <div className='mb-1.5 flex justify-center items-center'>
                  {c === 'fluid' ? <Expand size={16} /> : <Box size={16} />}
                </div>
                <span>{c === 'fluid' ? 'Tràn viền' : 'Hộp (Boxed)'}</span>
              </button>
            ))}
          </div>
        </div>

        {/* 6. Language Option */}
        <div>
          <h4 className='font-bold text-text-muted mb-2.5 uppercase text-xs tracking-wider'>
            Ngôn ngữ
          </h4>
          <div className='grid grid-cols-2 gap-2'>
            {(['vi', 'en'] as const).map((l) => (
              <button
                key={l}
                onClick={() => setLanguage(l)}
                className={`flex items-center justify-center gap-2 py-2 px-1.5 rounded-sm border text-xs font-semibold capitalize transition-all ${
                  language === l
                    ? 'border-text-muted text-text font-bold shadow-xs'
                    : 'border-border text-text-muted hover:bg-bg-subtle cursor-pointer'
                }`}
              >
                <span>{l === 'vi' ? '🇻🇳' : '🇺🇸'}</span>
                <span>{l === 'vi' ? 'Tiếng Việt' : 'English'}</span>
              </button>
            ))}
          </div>
        </div>

        <button
          type='button'
          onClick={handleReset}
          className='w-full py-2.5 border border-border hover:bg-bg-subtle text-text font-bold text-xs rounded-sm transition-colors cursor-pointer text-center'
        >
          Đặt lại mặc định
        </button>
      </div>
    </Drawer>
  )
}
