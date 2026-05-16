interface Props {
  label: string
  active: boolean
  onClick: () => void
}

export const LetterButton = ({ label, active, onClick }: Props) => (
  <button
    onClick={onClick}
    className={`px-2 py-1 text-[10px] font-bold rounded ${
      active ? 'bg-blue-600 text-white' : 'text-gray-500 hover:bg-gray-200'
    }`}
  >
    {label}
  </button>
)
