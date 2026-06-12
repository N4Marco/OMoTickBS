import { FileText } from 'lucide-react'
import { useCinemaKybOwner } from './hooks/useCinemaKybOwner'
import CinemasKybOwnerList from './CinemasKybOwnerList'
import CinemaKybOwnerDetail from './CinemaKybOwnerDetail'

export default function CinemasKybOwnerContainer() {
  const {
    cinemas,
    selectedCinemaId,
    selectedCinema,
    selectedCinemaStatus,
    currentStep,
    isLoadingList,
    isLoadingDetail,
    isSubmitting,
    handleSelectCinema,
    handleAddCinema,
    handleBasicInfoNext,
    handleBasicInfoDirectNext,
    handleDocumentSave,
    handleDocumentsNext,
    handleFinalSubmit,
    handleBack
  } = useCinemaKybOwner()

  return (
    <div className='flex h-[calc(100vh-112px)] m-6 gap-6'>
      {/* ─── LEFT PANEL: LIST ──────────────────────────────── */}
      <CinemasKybOwnerList
        cinemas={cinemas}
        isLoading={isLoadingList}
        selectedCinemaId={selectedCinemaId}
        onSelectCinema={handleSelectCinema}
        onAddCinema={handleAddCinema}
      />

      {/* ─── RIGHT PANEL: SCROLLABLE DETAIL VIEW ─────────────────────────── */}
      <div className='flex-1 rounded-sm bg-surface shadow-sm border border-border flex flex-col'>
        {selectedCinemaId ? (
          <div className='flex-1 overflow-y-auto no-scrollbar'>
            <CinemaKybOwnerDetail
              selectedCinema={selectedCinema}
              selectedCinemaStatus={selectedCinemaStatus}
              currentStep={currentStep}
              isLoadingDetail={isLoadingDetail}
              isSubmitting={isSubmitting}
              handleBasicInfoNext={handleBasicInfoNext}
              handleBasicInfoDirectNext={handleBasicInfoDirectNext}
              handleDocumentSave={handleDocumentSave}
              handleDocumentsNext={handleDocumentsNext}
              handleFinalSubmit={handleFinalSubmit}
              handleBack={handleBack}
            />
          </div>
        ) : (
          <div className='flex-1 bg-surface border border-border shadow-sm rounded-sm flex flex-col items-center justify-center p-8 text-center'>
            <div className='flex flex-col items-center gap-4 text-center max-w-sm'>
              <div className='flex h-16 w-16 items-center justify-center rounded-full bg-bg border border-border shadow-sm'>
                <FileText size={28} className='text-text-muted' />
              </div>
              <div>
                <h3 className='text-lg font-bold text-text'>
                  Hồ sơ KYB rạp chiếu
                </h3>
                <p className='mt-1.5 text-sm text-text-muted leading-relaxed'>
                  Chọn một rạp ở bên trái để cập nhật hồ sơ KYB, hoặc nhấn{' '}
                  <span className='font-semibold text-primary'>
                    "Thêm rạp mới"
                  </span>{' '}
                  để đăng ký rạp mới cho thương hiệu của bạn.
                </p>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
