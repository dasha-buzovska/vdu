type BirdSearchFieldProps = {
  id: string
  value: string
  onChange: (value: string) => void
}

export function BirdSearchField({ id, value, onChange }: BirdSearchFieldProps) {
  return (
    <>
      <label className="bird-catalog__search-label" htmlFor={id}>
        Пошук за українською назвою
      </label>
      <input
        className="bird-catalog__search"
        id={id}
        onChange={(event) => onChange(event.target.value)}
        placeholder="Почніть вводити назву…"
        type="search"
        value={value}
      />
    </>
  )
}
