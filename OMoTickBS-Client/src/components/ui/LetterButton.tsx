interface Props {
  label: string
  active: boolean
  onClick: () => void
}

export const LetterButton = ({ label, active, onClick }: Props) => (
  <button
    onClick={onClick}
    className={`px-2 py-1 text-[10px] font-bold rounded-sm border transition-all cursor-pointer ${
      active
        ? 'bg-brand-subtle text-brand border-brand/30'
        : 'text-text-subtle border-transparent hover:bg-brand-subtle/50 hover:text-brand'
    }`}
  >
    {label}
  </button>
)
