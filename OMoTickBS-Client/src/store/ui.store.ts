import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export interface UiState {
  theme: 'light' | 'dark' | 'system'
  primaryColor: 'blue' | 'purple' | 'green' | 'orange' | 'red' | 'default'
  density: 'compact' | 'comfortable' | 'spacious'
  layout: 'vertical' | 'horizontal' | 'mixed'
  container: 'fluid' | 'boxed'
  language: 'vi' | 'en'
  setTheme: (theme: UiState['theme']) => void
  setPrimaryColor: (color: UiState['primaryColor']) => void
  setDensity: (density: UiState['density']) => void
  setLayout: (layout: UiState['layout']) => void
  setContainer: (container: UiState['container']) => void
  setLanguage: (lang: UiState['language']) => void
  resetUiSettings: () => void
}

export const useUiStore = create<UiState>()(
  persist(
    (set) => ({
      theme: 'system',
      primaryColor: 'default',
      density: 'comfortable',
      layout: 'vertical',
      container: 'fluid',
      language: 'vi',
      setTheme: (theme) => set({ theme, primaryColor: 'default' }),
      setPrimaryColor: (primaryColor) => set({ primaryColor }),
      setDensity: (density) => set({ density }),
      setLayout: (layout) => set({ layout }),
      setContainer: (container) => set({ container }),
      setLanguage: (language) => set({ language }),
      resetUiSettings: () =>
        set({
          theme: 'system',
          primaryColor: 'default',
          density: 'comfortable',
          layout: 'vertical',
          container: 'fluid',
          language: 'vi'
        })
    }),
    {
      name: 'ui-settings-storage'
    }
  )
)
