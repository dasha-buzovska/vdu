import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import { getBirds, type Bird } from '../api/birdsApi'
import { getTeamInvitationDetails, type TeamInvitationDetails } from '../api/teamsApi'

const INVITATION_REFRESH_INTERVAL_MS = 60_000

function getErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Посилання недійсне або більше не доступне.'
  }
  return 'Не вдалося завантажити дані. Спробуйте ще раз.'
}

function formatDate(date: string): string {
  return new Intl.DateTimeFormat('uk-UA', {
    dateStyle: 'long',
    timeZone: 'UTC',
  }).format(new Date(`${date}T00:00:00Z`))
}

export default function ParticipantPage() {
  const { token = '' } = useParams()
  const [details, setDetails] = useState<TeamInvitationDetails | null>(null)
  const [isLoadingDetails, setIsLoadingDetails] = useState(true)
  const [detailsError, setDetailsError] = useState<unknown>(null)
  const [detailsRetry, setDetailsRetry] = useState(0)
  const [birds, setBirds] = useState<Bird[]>([])
  const [isLoadingBirds, setIsLoadingBirds] = useState(false)
  const [birdsError, setBirdsError] = useState<unknown>(null)
  const [birdsRetry, setBirdsRetry] = useState(0)

  useEffect(() => {
    let active = true
    setDetails(null)
    setDetailsError(null)
    setIsLoadingDetails(true)

    getTeamInvitationDetails(token)
      .then((result) => {
        if (active) setDetails(result)
      })
      .catch((error: unknown) => {
        if (active) setDetailsError(error)
      })
      .finally(() => {
        if (active) setIsLoadingDetails(false)
      })

    return () => {
      active = false
    }
  }, [detailsRetry, token])

  useEffect(() => {
    if (details?.status !== 'NOT_STARTED') return

    let active = true
    const intervalId = window.setInterval(() => {
      getTeamInvitationDetails(token)
        .then((result) => {
          if (active) {
            setDetails(result)
            setDetailsError(null)
          }
        })
        .catch((error: unknown) => {
          if (active) setDetailsError(error)
        })
    }, INVITATION_REFRESH_INTERVAL_MS)

    return () => {
      active = false
      window.clearInterval(intervalId)
    }
  }, [details?.status, token])

  useEffect(() => {
    if (details?.status !== 'IN_PROGRESS') {
      setBirds([])
      setBirdsError(null)
      setIsLoadingBirds(false)
      return
    }

    let active = true
    setIsLoadingBirds(true)
    setBirdsError(null)
    getBirds()
      .then((result) => {
        if (active) setBirds(result)
      })
      .catch((error: unknown) => {
        if (active) setBirdsError(error)
      })
      .finally(() => {
        if (active) setIsLoadingBirds(false)
      })

    return () => {
      active = false
    }
  }, [birdsRetry, details?.status, token])

  if (isLoadingDetails && details === null) {
    return (
      <main className="participant-page">
        <p className="participant-page__message" role="status">Завантажуємо запрошення…</p>
      </main>
    )
  }

  if (detailsError !== null && details === null) {
    return (
      <main className="participant-page">
        <section className="participant-card" aria-labelledby="participant-error-title">
          <h1 id="participant-error-title">Не вдалося відкрити запрошення</h1>
          <p className="participant-page__error" role="alert">{getErrorMessage(detailsError)}</p>
          <button
            className="participant-page__retry"
            onClick={() => setDetailsRetry((retry) => retry + 1)}
            type="button"
          >
            Спробувати ще раз
          </button>
        </section>
      </main>
    )
  }

  if (!details) return null

  return (
    <main className="participant-page">
      <header className="participant-page__header">
        <Link className="participant-page__brand" to="/">VDU</Link>
        <p>Великий день України</p>
      </header>

      <section className="participant-card" aria-labelledby="participant-team-name">
        <p className="participant-page__eyebrow">{details.competitionName}</p>
        <h1 id="participant-team-name">{details.teamName}</h1>

        {details.status === 'NOT_STARTED' && (
          <p className="participant-page__message">
            Ви є учасником команди «{details.teamName}». Додавання птахів буде доступне з{' '}
            <strong>{formatDate(details.startDate)}</strong>.
          </p>
        )}

        {details.status === 'IN_PROGRESS' && (
          <section className="participant-birds" aria-labelledby="participant-birds-title">
            <h2 id="participant-birds-title">Каталог птахів</h2>
            {isLoadingBirds && <p className="participant-page__message" role="status">Завантажуємо птахів…</p>}
            {!isLoadingBirds && birdsError !== null && (
              <div className="participant-page__error" role="alert">
                <p>{getErrorMessage(birdsError)}</p>
                <button
                  className="participant-page__retry"
                  onClick={() => setBirdsRetry((retry) => retry + 1)}
                  type="button"
                >
                  Спробувати ще раз
                </button>
              </div>
            )}
            {!isLoadingBirds && birdsError === null && birds.length === 0 && (
              <p className="participant-page__message">Каталог птахів порожній.</p>
            )}
            {!isLoadingBirds && birdsError === null && birds.length > 0 && (
              <ul className="participant-birds__list">
                {birds.map((bird) => (
                  <li className="participant-birds__item" key={bird.id}>
                    <span className="participant-birds__uk">{bird.nameUk}</span>
                    <span className="participant-birds__latin">{bird.nameLatin}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        )}

        {details.status === 'FINISHED' && (
          <p className="participant-page__message participant-page__message--finished" role="status">
            Посилання більше неактивне, конкурс минув.
          </p>
        )}
      </section>

      {detailsError !== null && details.status === 'NOT_STARTED' && (
        <p className="participant-page__poll-error" role="status">
          Не вдалося оновити статус конкурсу. Повторимо перевірку автоматично.
        </p>
      )}
    </main>
  )
}
