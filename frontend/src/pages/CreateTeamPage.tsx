import { useEffect, useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate, useParams } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import { createTeam } from '../api/teamsApi'
import { getCompetition, type Competition } from '../api/competitionsApi'
import { getRegions, type Region } from '../api/regionsApi'
import { useAuth } from '../auth/AuthContext'

type TeamFormState = {
  name: string
  regionId: string
  agreedToRules: boolean
}

function getFormState(state: unknown): Partial<TeamFormState> {
  if (typeof state !== 'object' || state === null) return {}
  const values = state as Partial<TeamFormState>
  return {
    ...(typeof values.name === 'string' ? { name: values.name } : {}),
    ...(typeof values.regionId === 'string' ? { regionId: values.regionId } : {}),
    ...(typeof values.agreedToRules === 'boolean' ? { agreedToRules: values.agreedToRules } : {}),
  }
}

function getPageErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову, щоб створити команду.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'У вас немає дозволу створювати команду для цього змагання.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Це змагання наразі не приймає команди.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Змагання не знайдено. Поверніться до списку змагань і виберіть інше.'
  }
  if (error instanceof ApiError && error.status === 400) {
    return error.message || 'Перевірте назву команди та вибраний регіон.'
  }
  return 'Не вдалося завантажити форму створення команди. Спробуйте ще раз.'
}

function getSubmissionErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та спробуйте створити команду.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'У вас немає дозволу створювати команду для цього змагання.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Змагання або вибраний регіон не знайдено. Оновіть сторінку та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Це змагання наразі не приймає команди.'
  }
  if (error instanceof ApiError && error.status === 400) {
    return error.message || 'Перевірте назву команди та вибраний регіон.'
  }
  return 'Не вдалося створити команду. Спробуйте ще раз.'
}

export default function CreateTeamPage() {
  const { currentUser, isAuthenticated, isLoading: isAuthLoading } = useAuth()
  const { id } = useParams()
  const location = useLocation()
  const navigate = useNavigate()
  const competitionId = id && /^[1-9]\d*$/.test(id) ? Number(id) : null
  const validCompetitionId =
    competitionId !== null && Number.isSafeInteger(competitionId) ? competitionId : null
  const initialFormState = getFormState(location.state)
  const [name, setName] = useState(initialFormState.name ?? '')
  const [regionId, setRegionId] = useState(initialFormState.regionId ?? '')
  const [agreedToRules, setAgreedToRules] = useState(initialFormState.agreedToRules ?? false)
  const [competition, setCompetition] = useState<Competition | null>(null)
  const [regions, setRegions] = useState<Region[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState<unknown>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [submitError, setSubmitError] = useState('')
  const [fieldErrors, setFieldErrors] = useState<{ name?: string; regionId?: string; consent?: string }>({})
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (isAuthLoading || !isAuthenticated || validCompetitionId === null) return

    let active = true
    setIsLoading(true)
    setLoadError(null)

    Promise.all([getCompetition(validCompetitionId), getRegions()])
      .then(([competitionResult, regionResults]) => {
        if (!active) return
        setCompetition(competitionResult)
        setRegions(regionResults)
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
  }, [isAuthLoading, isAuthenticated, validCompetitionId, reloadKey])

  if (isAuthLoading) return <p role="status">Перевіряємо сесію…</p>

  if (!isAuthenticated || !currentUser) {
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  if (validCompetitionId === null) {
    return (
      <section className="team-form-page">
        <h1>Змагання не знайдено</h1>
        <p className="page-message">Щоб створити команду, спочатку виберіть змагання.</p>
        <Link className="back-link" to="/competitions">← До списку змагань</Link>
      </section>
    )
  }
  const teamCompetitionId = validCompetitionId

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitError('')
    const nextErrors: typeof fieldErrors = {}
    if (!name.trim()) nextErrors.name = 'Введіть назву команди.'
    if (!regionId) nextErrors.regionId = 'Виберіть регіон.'
    if (!agreedToRules) nextErrors.consent = 'Підтвердьте згоду з правилами.'
    setFieldErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0) return

    setIsSubmitting(true)
    try {
      const createdTeam = await createTeam(teamCompetitionId, {
        name: name.trim(),
        regionId: Number(regionId),
      })
      navigate(`/competitions/${teamCompetitionId}`, {
        replace: true,
        state: { createdTeamName: createdTeam.name },
      })
    } catch (error) {
      if (error instanceof ApiError && error.status === 409
        && error.message === 'Team name is already taken') {
        setFieldErrors((errors) => ({
          ...errors,
          name: 'Команда з такою назвою вже існує. Будь ласка, оберіть іншу назву.',
        }))
      } else {
        setSubmitError(getSubmissionErrorMessage(error))
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  const formState: TeamFormState = { name, regionId, agreedToRules }

  return (
    <section className="team-form-page" aria-labelledby="create-team-title">
      <Link className="back-link" to={`/competitions/${validCompetitionId}`}>
        ← До змагання
      </Link>
      <h1 id="create-team-title">Створити команду</h1>

      {isLoading && <p className="page-message" role="status">Завантажуємо дані…</p>}

      {!isLoading && loadError !== null && (
        <div className="page-message page-message--error" role="alert">
          <p>{getPageErrorMessage(loadError)}</p>
          <button className="text-button" type="button" onClick={() => setReloadKey((key) => key + 1)}>
            Спробувати ще раз
          </button>
        </div>
      )}

      {!isLoading && loadError === null && competition !== null && (
        competition.status !== 'PUBLISHED' ? (
          <div className="page-message">
            <p>Це змагання наразі не приймає команди.</p>
            <Link to={`/competitions/${validCompetitionId}`}>Повернутися до змагання</Link>
          </div>
        ) : (
          <>
            <p className="team-form-page__intro">Змагання: <strong>{competition.name}</strong></p>
            {regions.length === 0 ? (
              <div className="page-message">
                <p>Регіони недоступні. Спробуйте оновити дані.</p>
                <button className="text-button" type="button" onClick={() => setReloadKey((key) => key + 1)}>
                  Спробувати ще раз
                </button>
              </div>
            ) : (
              <form className="team-form auth-form" noValidate onSubmit={handleSubmit}>
                <label htmlFor="team-name">Назва команди</label>
                <input
                  aria-invalid={Boolean(fieldErrors.name)}
                  aria-describedby={fieldErrors.name ? 'team-name-error' : undefined}
                  id="team-name"
                  maxLength={255}
                  name="name"
                  onChange={(event) => {
                    setName(event.target.value)
                    if (fieldErrors.name) setFieldErrors((errors) => ({ ...errors, name: undefined }))
                  }}
                  required
                  value={name}
                />
                {fieldErrors.name && <span className="form-field-error" id="team-name-error">{fieldErrors.name}</span>}

                <label htmlFor="team-region">Регіон</label>
                <select
                  aria-invalid={Boolean(fieldErrors.regionId)}
                  aria-describedby={fieldErrors.regionId ? 'team-region-error' : undefined}
                  id="team-region"
                  name="regionId"
                  onChange={(event) => {
                    setRegionId(event.target.value)
                    if (fieldErrors.regionId) setFieldErrors((errors) => ({ ...errors, regionId: undefined }))
                  }}
                  required
                  value={regionId}
                >
                  <option value="">Оберіть регіон</option>
                  {regions.map((region) => (
                    <option key={region.id} value={region.id}>{region.name}</option>
                  ))}
                </select>
                {fieldErrors.regionId && <span className="form-field-error" id="team-region-error">{fieldErrors.regionId}</span>}

                <label className="team-form__consent">
                  <input
                    checked={agreedToRules}
                    onChange={(event) => {
                      setAgreedToRules(event.target.checked)
                      if (event.target.checked) {
                        setFieldErrors((errors) => ({ ...errors, consent: undefined }))
                      }
                    }}
                    type="checkbox"
                  />
                  <span>
                    Я ознайомився/ознайомилася з{' '}
                    <Link to="/rules" state={{ returnTo: location.pathname, formValues: formState }}>
                      правилами
                    </Link>{' '}
                    змагання та погоджуюся їх дотримуватися.
                  </span>
                </label>
                {fieldErrors.consent && <span className="form-field-error">{fieldErrors.consent}</span>}

                {submitError && <p className="auth-form__error" role="alert">{submitError}</p>}

                <button disabled={!agreedToRules || isSubmitting} type="submit">
                  {isSubmitting ? 'Створюємо команду…' : 'Створити команду'}
                </button>
              </form>
            )}
          </>
        )
      )}
    </section>
  )
}
