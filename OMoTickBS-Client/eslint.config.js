/* eslint-disable prettier/prettier */

import js from '@eslint/js'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'
import tseslint from 'typescript-eslint'
import { defineConfig } from 'eslint/config'
import eslintPluginPrettierRecommended from 'eslint-plugin-prettier/recommended'

export default defineConfig([
  {
    ignores: ['dist/*', 'node_modules']
  },
  eslintPluginPrettierRecommended,
  {
    files: ['**/*.{js,jsx,ts,tsx}'],
    extends: [
      js.configs.recommended,
      tseslint.configs.recommended,
      reactHooks.configs.flat.recommended,
      reactRefresh.configs.vite
    ],
    // Note: Đã thêm rules này
    rules: {
      'prettier/prettier': [
        'error',
        {
          singleQuote: true,     // Bắt buộc dùng nháy đơn trong JavaScript
          jsxSingleQuote: true,  // Bắt buộc dùng nháy đơn trong cả JSX (thuộc tính của thẻ)
          semi: false,           // Không dùng ;
          trailingComma: 'none', // không thêm , ở cuối phần tử trong danh sách
          endOfLine: 'auto'      // tự động xử lý kết thúc dòng theo hệ điều hành (Windows, Unix, etc.)
        }
      ],
      'react-refresh/only-export-components': 'off',
    }
  }
])
