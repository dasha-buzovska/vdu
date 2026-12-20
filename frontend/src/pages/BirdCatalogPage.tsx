import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import {
  createBird,
  deleteBird,
  getBirdCatalog,
  updateBird,
  type Bird,
  type BirdRarityStatus,
  type BirdRequest,
} from '../api/birdsApi'
import { useAuth } from '../auth/AuthContext'

type BirdField = keyof BirdRequest
type BirdFieldErrors = Partial<Record<BirdField, string>>

const EMPTY_VALUES: BirdRequest = { nameUk: '', nameLatin: '' }

function getLoadErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  return 'Не вдалося завантажити каталог птахів. Спробуйте ще раз.'
}

function getSaveErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Керувати каталогом птахів може лише адміністратор.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Птаха не знайдено. Оновіть сторінку та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Птах із такою українською або латинською назвою вже існує.'
  }
  if (error instanceof ApiError && error.status === 400) {
    return 'Перевірте, що всі назви заповнені та не перевищують 100 символів.'
  }
  return 'Не вдалося зберегти зміни. Спробуйте ще раз.'
}

function getDeleteErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Видаляти птахів може лише адміністратор.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Птаха не знайдено. Оновіть сторінку та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Не вдалося видалити птаха: на нього посилаються інші записи.'
  }
  return 'Не вдалося видалити птаха. Спробуйте ще раз.'
}

export default function BirdCatalogPage() {
  const { currentUser, isLoading: isAuthLoading } = useAuth()
  const [birds, setBirds] = useState<(Bird & { rarityStatus: BirdRarityStatus })[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState<unknown>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [search, setSearch] = useState('')
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingBird, setEditingBird] = useState<Bird | null>(null)
  const [values, setValues] = useState<BirdRequest>(EMPTY_VALUES)
  const [fieldErrors, setFieldErrors] = useState<BirdFieldErrors>({})
  const [formError, setFormError] = useState('')
  const [notice, setNotice] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [deletingBirdId, setDeletingBirdId] = useState<number | null>(null)
  const requestId = useRef(0)

  useEffect(() => {
    if (isAuthLoading || currentUser?.role !== 'ADMIN') {
      setIsLoading(false)
      return
    }

    const currentRequestId = ++requestId.current
    setIsLoading(true)
    setLoadError(null)
    const timeoutId = window.setTimeout(() => {
      getBirdCatalog(search)
        .then((result) => {
          if (currentRequestId === requestId.current) setBirds(result)
        })
        .catch((error: unknown) => {
          if (currentRequestId === requestId.current) setLoadError(error)
        })
        .finally(() => {
          if (currentRequestId === requestId.current) setIsLoading(false)
        })
    }, 300)

    return () => {
      window.clearTimeout(timeoutId)
    }
  }, [currentUser?.role, isAuthLoading, reloadKey, search])

  if (isAuthLoading) {
    return <p role="status">Перевіряємо сесію…</p>
  }
  if (!currentUser) {
    return <Navigate to="/login" replace />
  }
  if (currentUser.role !== 'ADMIN') {
    return <Navigate to="/competitions" replace />
  }

  function startCreate() {
    setEditingBird(null)
    setValues(EMPTY_VALUES)
    setFieldErrors({})
    setFormError('')
    setNotice('')
    setIsFormOpen(true)
  }

  function startEdit(bird: Bird) {
    setEditingBird(bird)
    setValues({
      nameUk: bird.nameUk,
      nameLatin: bird.nameLatin,
    })
    setFieldErrors({})
    setFormError('')
    setNotice('')
    setIsFormOpen(true)
  }

  function updateField(field: BirdField, value: string) {
    setValues((current) => ({ ...current, [field]: value }))
    setFieldErrors((current) => ({ ...current, [field]: undefined }))
    setFormError('')
  }

  function validate(): BirdFieldErrors {
    const errors: BirdFieldErrors = {}
    const labels: Record<BirdField, string> = {
      nameUk: 'українську',
      nameLatin: 'латинська',
    }
    for (const field of Object.keys(labels) as BirdField[]) {
      if (!values[field].trim()) {
        errors[field] = `Введіть ${labels[field]} назву.`
      } else if (values[field].trim().length > 100) {
        errors[field] = 'Назва не може бути довшою за 100 символів.'
      }
    }
    return errors
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setNotice('')
    const errors = validate()
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) return

    const request = {
      nameUk: values.nameUk.trim(),
      nameLatin: values.nameLatin.trim(),
    }
    setIsSubmitting(true)
    try {
      if (editingBird) {
        await updateBird(editingBird.id, request)
        setNotice('Зміни успішно збережено.')
      } else {
        await createBird(request)
        setNotice('Птаха успішно додано до каталогу.')
      }
      setIsFormOpen(false)
      setEditingBird(null)
      setValues(EMPTY_VALUES)
      setReloadKey((key) => key + 1)
    } catch (error) {
      setFormError(getSaveErrorMessage(error))
    } finally {
      setIsSubmitting(false)
    }
  }

  async function handleDelete(bird: Bird) {
    if (!window.confirm(`Видалити «${bird.nameUk}» з каталогу?`)) return

    setNotice('')
    setDeletingBirdId(bird.id)
    try {
      await deleteBird(bird.id)
      setNotice(`Птаха «${bird.nameUk}» видалено.`)
      setReloadKey((key) => key + 1)
    } catch (error) {
      setFormError(getDeleteErrorMessage(error))
    } finally {
      setDeletingBirdId(null)
    }
  }

  return (
    <section className="bird-catalog" aria-labelledby="bird-catalog-title">
      <Link className="back-link" to="/competitions">
        ← До змагань
      </Link>
      <div className="bird-catalog__heading">
        <div>
          <p className="welcome__eyebrow">Адміністрування</p>
          <h1 id="bird-catalog-title">Каталог птахів</h1>
        </div>
        {!isFormOpen && (
          <button className="bird-catalog__add-button" onClick={startCreate} type="button">
            Додати птаха
          </button>
        )}
      </div>

      <label className="bird-catalog__search-label" htmlFor="bird-search">
        Пошук за українською назвою
      </label>
      <input
        className="bird-catalog__search"
        id="bird-search"
        onChange={(event) => {
          requestId.current += 1
          setSearch(event.target.value)
        }}
        placeholder="Почніть вводити назву…"
        type="search"
        value={search}
      />

      {notice && (
        <p className="success-message" role="status">
          {notice}
        </p>
      )}
      {formError && (
        <p className="page-message page-message--error" role="alert">
          {formError}
        </p>
      )}

      {isFormOpen && (
        <form className="bird-form auth-form" noValidate onSubmit={handleSubmit}>
          <h2>{editingBird ? 'Редагувати птаха' : 'Новий птах'}</h2>
          <label htmlFor="bird-name-uk">Українська назва</label>
          <input
            aria-describedby={fieldErrors.nameUk ? 'bird-name-uk-error' : undefined}
            aria-invalid={Boolean(fieldErrors.nameUk)}
            id="bird-name-uk"
            maxLength={100}
            onChange={(event) => updateField('nameUk', event.target.value)}
            required
            value={values.nameUk}
          />
          {fieldErrors.nameUk && (
            <span className="form-field-error" id="bird-name-uk-error">{fieldErrors.nameUk}</span>
          )}

          <label htmlFor="bird-name-latin">Латинська назва</label>
          <input
            aria-describedby={fieldErrors.nameLatin ? 'bird-name-latin-error' : undefined}
            aria-invalid={Boolean(fieldErrors.nameLatin)}
            id="bird-name-latin"
            maxLength={100}
            onChange={(event) => updateField('nameLatin', event.target.value)}
            required
            value={values.nameLatin}
          />
          {fieldErrors.nameLatin && (
            <span className="form-field-error" id="bird-name-latin-error">{fieldErrors.nameLatin}</span>
          )}

          <div className="bird-form__actions">
            <button disabled={isSubmitting} type="submit">
              {isSubmitting ? 'Зберігаємо…' : editingBird ? 'Зберегти зміни' : 'Додати птаха'}
            </button>
            <button
              className="bird-form__cancel"
              disabled={isSubmitting}
              onClick={() => setIsFormOpen(false)}
              type="button"
            >
              Скасувати
            </button>
          </div>
        </form>
      )}

      {isLoading && <p className="page-message" role="status">Завантажуємо каталог…</p>}
      {!isLoading && loadError !== null && (
        <div className="page-message page-message--error" role="alert">
          <p>{getLoadErrorMessage(loadError)}</p>
          <button className="text-button" onClick={() => setReloadKey((key) => key + 1)} type="button">
            Спробувати ще раз
          </button>
        </div>
      )}
      {!isLoading && loadError === null && birds.length === 0 && search.trim() && (
        <p className="page-message">No birds found</p>
      )}
      {!isLoading && loadError === null && birds.length === 0 && !search.trim() && (
        <p className="page-message">Каталог порожній. Додайте першого птаха.</p>
      )}
      {!isLoading && loadError === null && birds.length > 0 && (
        <div className="bird-table-wrap">
          <table className="bird-table">
            <thead>
              <tr>
                <th scope="col">Українська назва</th>
                <th scope="col">Латинська назва</th>
                <th scope="col">Rarity Status</th>
                <th scope="col">Дії</th>
              </tr>
            </thead>
            <tbody>
              {birds.map((bird) => (
                <tr key={bird.id}>
                  <td>{bird.nameUk}</td>
                  <td className="bird-card__latin">{bird.nameLatin}</td>
                  <td>
                    <Link
                      aria-label={`Керувати рідкістю птаха «${bird.nameUk}» (${bird.rarityStatus})`}
                      className={`rarity-status rarity-status--${bird.rarityStatus.toLowerCase()} rarity-status-link`}
                      to={`/admin/birds/${bird.id}/rarity`}
                    >
                      {bird.rarityStatus}
                    </Link>
                  </td>
                  <td>
                    <div className="bird-card__actions">
                      <button className="text-button" onClick={() => startEdit(bird)} type="button">
                        Редагувати
                      </button>
                      <button
                        className="text-button bird-card__delete"
                        disabled={deletingBirdId === bird.id}
                        onClick={() => void handleDelete(bird)}
                        type="button"
                      >
                        {deletingBirdId === bird.id ? 'Видаляємо…' : 'Видалити'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
