import { useEffect, useState, type FormEvent } from 'react'
import { Link, Navigate, useParams } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import {
  createBirdRarity,
  deleteBirdRarity,
  getBirdCatalog,
  getBirdRarities,
  updateBirdRarity,
  type BirdCatalogEntry,
  type BirdRarityRecord,
  type BirdRarityRequest,
  type BirdSeason,
} from '../api/birdsApi'
import { getRegions, type Region } from '../api/regionsApi'
import { useAuth } from '../auth/AuthContext'

type FormMode = 'RARE_CREATE' | 'RARE_EDIT' | 'UNCOMMON_CREATE' | 'UNCOMMON_EDIT' | null

const SEASONS: { value: BirdSeason; label: string }[] = [
  { value: 'SPRING', label: 'Весна' },
  { value: 'SUMMER', label: 'Літо' },
  { value: 'AUTUMN', label: 'Осінь' },
  { value: 'WINTER', label: 'Зима' },
  { value: 'ALL_YEAR', label: 'Весь рік' },
]

function getErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Керувати рідкістю може лише адміністратор.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Птаха, регіон або запис рідкості не знайдено.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Такий запис рідкості вже існує для цього птаха.'
  }
  if (error instanceof ApiError && error.status === 400) {
    return 'Перевірте статус, регіон і сезон запису.'
  }
  return 'Не вдалося виконати операцію. Спробуйте ще раз.'
}

export default function BirdRarityPage() {
  const { currentUser, isLoading: isAuthLoading } = useAuth()
  const { birdId: birdIdParam } = useParams()
  const parsedBirdId = birdIdParam && /^[1-9]\d*$/.test(birdIdParam) ? Number(birdIdParam) : NaN
  const birdId = Number.isSafeInteger(parsedBirdId) ? parsedBirdId : null
  const [bird, setBird] = useState<BirdCatalogEntry | null>(null)
  const [rarities, setRarities] = useState<BirdRarityRecord[]>([])
  const [regions, setRegions] = useState<Region[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState<unknown>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [formMode, setFormMode] = useState<FormMode>(null)
  const [editingRecord, setEditingRecord] = useState<BirdRarityRecord | null>(null)
  const [regionId, setRegionId] = useState('')
  const [season, setSeason] = useState<BirdSeason>('SPRING')
  const [formError, setFormError] = useState('')
  const [notice, setNotice] = useState('')
  const [isSaving, setIsSaving] = useState(false)
  const [deletingId, setDeletingId] = useState<number | null>(null)

  useEffect(() => {
    if (isAuthLoading || currentUser?.role !== 'ADMIN' || birdId === null) {
      setIsLoading(false)
      return
    }

    let active = true
    setIsLoading(true)
    setLoadError(null)
    Promise.all([getBirdCatalog(), getBirdRarities(birdId), getRegions()])
      .then(([catalog, birdRarities, availableRegions]) => {
        if (!active) return
        setBird(catalog.find((entry) => entry.id === birdId) ?? null)
        setRarities(birdRarities)
        setRegions(availableRegions)
      })
      .catch((error: unknown) => {
        if (active) setLoadError(error)
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })

    return () => {
      active = false
    }
  }, [birdId, currentUser?.role, isAuthLoading, reloadKey])

  if (isAuthLoading) return <p role="status">Перевіряємо сесію…</p>
  if (!currentUser) return <Navigate to="/login" replace />
  if (currentUser.role !== 'ADMIN') return <Navigate to="/competitions" replace />

  function openForm(mode: Exclude<FormMode, null>, record: BirdRarityRecord | null = null) {
    setFormMode(mode)
    setEditingRecord(record)
    setRegionId(record?.regionId?.toString() ?? '')
    setSeason(record?.season ?? 'SPRING')
    setFormError('')
    setNotice('')
  }

  function closeForm() {
    setFormMode(null)
    setEditingRecord(null)
    setFormError('')
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!formMode || !bird || isSaving) return
    setFormError('')
    setNotice('')

    const isUncommon = formMode.startsWith('UNCOMMON')
    if (isUncommon && !regionId) {
      setFormError('Оберіть регіон.')
      return
    }

    const request: BirdRarityRequest = isUncommon
      ? { status: 'UNCOMMON', regionId: Number(regionId), season }
      : { status: 'RARE' }

    setIsSaving(true)
    try {
      if (formMode.endsWith('EDIT') && editingRecord) {
        await updateBirdRarity(bird.id, editingRecord.id, request)
        setNotice('Запис рідкості оновлено.')
      } else {
        await createBirdRarity(bird.id, request)
        setNotice(isUncommon ? 'Регіональну рідкість додано.' : 'Абсолютну рідкість додано.')
      }
      closeForm()
      setReloadKey((key) => key + 1)
    } catch (error) {
      setFormError(getErrorMessage(error))
    } finally {
      setIsSaving(false)
    }
  }

  async function handleDelete(record: BirdRarityRecord) {
    if (!bird || !window.confirm('Видалити цей запис рідкості?')) return
    setFormError('')
    setNotice('')
    setDeletingId(record.id)
    try {
      await deleteBirdRarity(bird.id, record.id)
      setNotice('Запис рідкості видалено.')
      setReloadKey((key) => key + 1)
    } catch (error) {
      setFormError(getErrorMessage(error))
    } finally {
      setDeletingId(null)
    }
  }

  const rareRecord = rarities.find((record) => record.status === 'RARE') ?? null
  const uncommonRecords = rarities.filter((record) => record.status === 'UNCOMMON')
  const isFormUncommon = formMode?.startsWith('UNCOMMON') ?? false

  return (
    <section className="bird-rarity-page" aria-labelledby="bird-rarity-title">
      <Link className="back-link" to="/admin/birds">
        ← До каталогу птахів
      </Link>

      {isLoading && <p className="page-message" role="status">Завантажуємо рідкість птаха…</p>}
      {!isLoading && loadError !== null && (
        <div className="page-message page-message--error" role="alert">
          <p>{getErrorMessage(loadError)}</p>
          <button className="text-button" onClick={() => setReloadKey((key) => key + 1)} type="button">
            Спробувати ще раз
          </button>
        </div>
      )}
      {!isLoading && loadError === null && bird === null && (
        <p className="page-message">Птаха не знайдено.</p>
      )}

      {!isLoading && loadError === null && bird && (
        <>
          <p className="welcome__eyebrow">Адміністрування рідкості</p>
          <h1 className="bird-rarity-page__title" id="bird-rarity-title">{bird.nameUk}</h1>
          <p className="bird-rarity-page__latin">{bird.nameLatin}</p>
          {notice && <p className="success-message" role="status">{notice}</p>}
          {formError && <p className="page-message page-message--error" role="alert">{formError}</p>}

          <section className="rarity-section" aria-labelledby="absolute-rarity-title">
            <div className="rarity-section__heading">
              <div>
                <h2 id="absolute-rarity-title">Абсолютна рідкість</h2>
                <p>RARE застосовується до виду незалежно від регіону та сезону.</p>
              </div>
              {!rareRecord && (
                <button className="bird-catalog__add-button" onClick={() => openForm('RARE_CREATE')} type="button">
                  Додати RARE
                </button>
              )}
            </div>
            {rareRecord ? (
              <div className="rarity-record">
                <span className="rarity-status rarity-status--rare">RARE</span>
                <div className="bird-card__actions">
                  <button className="text-button" onClick={() => openForm('RARE_EDIT', rareRecord)} type="button">
                    Редагувати
                  </button>
                  <button
                    className="text-button bird-card__delete"
                    disabled={deletingId === rareRecord.id}
                    onClick={() => void handleDelete(rareRecord)}
                    type="button"
                  >
                    {deletingId === rareRecord.id ? 'Видаляємо…' : 'Видалити'}
                  </button>
                </div>
              </div>
            ) : (
              <p className="page-message">Абсолютний запис RARE відсутній.</p>
            )}
          </section>

          <section className="rarity-section" aria-labelledby="regional-rarity-title">
            <div className="rarity-section__heading">
              <div>
                <h2 id="regional-rarity-title">Регіональна та сезонна рідкість</h2>
                <p>UNCOMMON стосується конкретного регіону та сезону.</p>
              </div>
              <button
                className="bird-catalog__add-button"
                onClick={() => openForm('UNCOMMON_CREATE')}
                type="button"
              >
                Додати UNCOMMON
              </button>
            </div>
            {uncommonRecords.length === 0 ? (
              <p className="page-message">Регіональні записи UNCOMMON відсутні.</p>
            ) : (
              <div className="bird-table-wrap">
                <table className="bird-table">
                  <thead>
                    <tr>
                      <th scope="col">Регіон</th>
                      <th scope="col">Сезон</th>
                      <th scope="col">Статус</th>
                      <th scope="col">Дії</th>
                    </tr>
                  </thead>
                  <tbody>
                    {uncommonRecords.map((record) => (
                      <tr key={record.id}>
                        <td>{record.regionName}</td>
                        <td>{SEASONS.find((item) => item.value === record.season)?.label}</td>
                        <td><span className="rarity-status rarity-status--uncommon">UNCOMMON</span></td>
                        <td>
                          <div className="bird-card__actions">
                            <button
                              className="text-button"
                              onClick={() => openForm('UNCOMMON_EDIT', record)}
                              type="button"
                            >
                              Редагувати
                            </button>
                            <button
                              className="text-button bird-card__delete"
                              disabled={deletingId === record.id}
                              onClick={() => void handleDelete(record)}
                              type="button"
                            >
                              {deletingId === record.id ? 'Видаляємо…' : 'Видалити'}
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

          {formMode && (
            <form className="bird-form auth-form rarity-form" noValidate onSubmit={handleSubmit}>
              <h2>
                {isFormUncommon
                  ? editingRecord ? 'Редагувати UNCOMMON' : 'Новий запис UNCOMMON'
                  : editingRecord ? 'Редагувати RARE' : 'Новий запис RARE'}
              </h2>
              {!isFormUncommon ? (
                <p>RARE є абсолютним статусом і не має регіону чи сезону.</p>
              ) : (
                <>
                  <label htmlFor="rarity-region">Регіон</label>
                  <select
                    id="rarity-region"
                    onChange={(event) => setRegionId(event.target.value)}
                    required
                    value={regionId}
                  >
                    <option value="">Оберіть регіон</option>
                    {regions.map((region) => (
                      <option key={region.id} value={region.id}>{region.name}</option>
                    ))}
                  </select>

                  <label htmlFor="rarity-season">Сезон</label>
                  <select
                    id="rarity-season"
                    onChange={(event) => setSeason(event.target.value as BirdSeason)}
                    required
                    value={season}
                  >
                    {SEASONS.map((item) => (
                      <option key={item.value} value={item.value}>{item.label}</option>
                    ))}
                  </select>
                </>
              )}
              <div className="bird-form__actions">
                <button disabled={isSaving} type="submit">
                  {isSaving ? 'Зберігаємо…' : 'Зберегти'}
                </button>
                <button className="bird-form__cancel" disabled={isSaving} onClick={closeForm} type="button">
                  Скасувати
                </button>
              </div>
            </form>
          )}
        </>
      )}
    </section>
  )
}
