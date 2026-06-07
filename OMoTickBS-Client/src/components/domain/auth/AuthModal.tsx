import { useState, useRef, useEffect } from 'react'
import { Modal } from 'antd'
import {
  selectAuthMode,
  selectIsAuthModalOpen,
  useAuthStore
} from '@/store/auth.store'
import { LoginForm } from './LoginForm'
import { RegisterForm } from './RegisterForm'

export function AuthModal() {
  const isAuthModalOpen = useAuthStore(selectIsAuthModalOpen)
  const authMode = useAuthStore(selectAuthMode)
  const setAuthModalOpen = useAuthStore((s) => s.setAuthModalOpen)

  const [height, setHeight] = useState<number | undefined>(undefined)
  const loginRef = useRef<HTMLDivElement>(null)
  const registerRef = useRef<HTMLDivElement>(null)

  // Observer cho height giữa 2 form
  useEffect(() => {
    const updateHeight = () => {
      const activeElement =
        authMode === 'login' ? loginRef.current : registerRef.current
      if (activeElement && activeElement.offsetHeight > 0) {
        setHeight(activeElement.offsetHeight)
      }
    }

    updateHeight()

    const observer = new ResizeObserver(() => {
      updateHeight()
    })

    if (loginRef.current) observer.observe(loginRef.current)
    if (registerRef.current) observer.observe(registerRef.current)

    return () => {
      setHeight(undefined)
      observer.disconnect()
    }
  }, [authMode, isAuthModalOpen])

  return (
    <Modal
      open={isAuthModalOpen}
      onCancel={() => setAuthModalOpen(false)}
      footer={null}
      width={480}
      centered
      destroyOnHidden
      className='rounded-sm'
    >
      <div
        className='relative w-full overflow-hidden transition-[height] duration-200 ease-in-out'
        style={{ height: height ? `${height}px` : 'auto' }}
      >
        <div
          ref={loginRef}
          className={`w-full px-2 py-6 transition-all duration-200 ease-in-out ${
            authMode === 'login'
              ? 'relative translate-x-0 opacity-100 pointer-events-auto'
              : 'absolute top-0 left-0 -translate-x-full opacity-0 pointer-events-none'
          }`}
        >
          <LoginForm />
        </div>

        <div
          ref={registerRef}
          className={`w-full px-2 py-6 transition-all duration-200 ease-in-out ${
            authMode === 'register'
              ? 'relative translate-x-0 opacity-100 pointer-events-auto'
              : 'absolute top-0 left-0 translate-x-full opacity-0 pointer-events-none'
          }`}
        >
          <RegisterForm />
        </div>
      </div>
    </Modal>
  )
}
