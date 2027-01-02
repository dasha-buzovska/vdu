import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import { getBirds, type Bird } from '../api/birdsApi'
import { BirdSearchField } from '../birds/BirdSearchField'
import { useBirdSearch } from '../birds/useBirdSearch'
import { getCompetition, updateCompetition, type Competition } from '../api/competitionsApi'
import {
  createTeamInvitation,
  getMyTeam,
  synchronizeTeamBirdCounts,
  type BirdCountDetails,
  type MyTeam,
  type TeamInvitationResponse,
} from '../api/teamsApi'
import { useAuth } from '../auth/AuthContext'
import {
  formatCompetitionDate,
  getCompetitionTiming,
  getCompetitionTimingLabel,
} from '../competitions/competitionPresentation'

function getLoadErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Щоб переглянути змагання, увійдіть у свій обліковий запис.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'У вас немає доступу до цього змагання.'
  }
  return 'Не вдалося завантажити змагання. Спробуйте ще раз.'
}

function getPublishErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Опублікувати змагання може лише адміністратор.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Змагання не знайдено. Оновіть список змагань.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Змагання вже опубліковане або його статус змінився. Оновіть сторінку.'
  }
  if (error instanceof ApiError && error.status === 400) {
    return error.message.startsWith('Request failed')
      ? 'Не вдалося опублікувати змагання через помилку в даних.'
      : `Не вдалося опублікувати змагання: ${error.message}`
  }
  return 'Не вдалося опублікувати змагання. Спробуйте ще раз.'
}

function getInvitationErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Створити посилання може лише капітан команди або адміністратор.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Команду або її участь у змаганні не знайдено.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Для цієї команди вже є активне посилання. Повторно отримати його наразі неможливо.'
  }
  return 'Не вдалося створити посилання. Спробуйте ще раз.'
}

function formatInvitationExpiration(expiresAt: string): string {
  const date = new Date(expiresAt)
  if (Number.isNaN(date.getTime())) return expiresAt
  return new Intl.DateTimeFormat('uk-UA', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date)
}

function getBirdCountErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Керувати кількістю може лише капітан команди або адміністратор.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Команду, птаха або запис кількості не знайдено.'
  }
  if (error instanceof ApiError && error.status === 400) {
    return 'Перевірте список птахів: кількість має бути цілим числом від 0 до 2 147 483 647.'
  }
  return 'Не вдалося зберегти зміни кількості птахів. Спробуйте ще раз.'
}

type TeamBirdDraft = BirdCountDetails & { quantity: string }

export default function CompetitionDetailsPage() {
  const { currentUser } = useAuth()
  const { id } = useParams()
  const location = useLocation()
  const [competition, setCompetition] = useState<Competition | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [isPublishing, setIsPublishing] = useState(false)
  const [publishError, setPublishError] = useState('')
  const [publishSucceeded, setPublishSucceeded] = useState(false)
  const [myTeam, setMyTeam] = useState<MyTeam | undefined>()
  const [teamLoading, setTeamLoading] = useState(true)
  const [teamError, setTeamError] = useState<unknown>(null)
  const [invitation, setInvitation] = useState<TeamInvitationResponse | null>(null)
  const [isCreatingInvitation, setIsCreatingInvitation] = useState(false)
  const [invitationError, setInvitationError] = useState('')
  const [copyMessage, setCopyMessage] = useState('')
  const [copyError, setCopyError] = useState('')
  const [birdSearch, setBirdSearch] = useState('')
  const [draftBirds, setDraftBirds] = useState<TeamBirdDraft[]>([])
  const [isSavingBirdCounts, setIsSavingBirdCounts] = useState(false)
  const [birdCountError, setBirdCountError] = useState('')
  const [birdCountMessage, setBirdCountMessage] = useState('')
  const competitionId = id && /^[1-9]\d*$/.test(id) ? Number(id) : null
  const validCompetitionId =
    competitionId !== null && Number.isSafeInteger(competitionId) ? competitionId : null

  useEffect(() => {
    if (validCompetitionId === null) {
      setLoading(false)
      return
    }

    let active = true
    setLoading(true)
    setCompetition(null)
    setError(null)

    getCompetition(validCompetitionId)
      .then((result) => {
        if (active) setCompetition(result)
      })
      .catch((requestError: unknown) => {
        if (active) setError(requestError)
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [validCompetitionId, reloadKey])

  useEffect(() => {
    if (validCompetitionId === null || !currentUser) {
      setMyTeam(undefined)
      setTeamError(null)
      setTeamLoading(false)
      setInvitation(null)
      setInvitationError('')
      setCopyMessage('')
      setCopyError('')
      setBirdSearch('')
      setBirdCountError('')
      setBirdCountMessage('')
      setDraftBirds([])
      return
    }

    let active = true
    setTeamLoading(true)
    setMyTeam(undefined)
    setTeamError(null)
    setInvitation(null)
    setInvitationError('')
    setCopyMessage('')
    setCopyError('')

    getMyTeam(validCompetitionId)
      .then((result) => {
        if (active) setMyTeam(result)
      })
      .catch((requestError: unknown) => {
        if (active) setTeamError(requestError)
      })
      .finally(() => {
        if (active) setTeamLoading(false)
      })

    return () => {
      active = false
    }
  }, [validCompetitionId, currentUser?.id, reloadKey, location.key])

  useEffect(() => {
    setDraftBirds((myTeam?.birdCounts ?? []).map((bird) => ({
      ...bird,
      quantity: String(bird.count),
    })))
  }, [myTeam])

  const notFound = validCompetitionId === null || (error instanceof ApiError && error.status === 404)
  const timing = competition === null ? null : getCompetitionTiming(competition)
  const canEditBirdCounts = Boolean(myTeam && timing !== null && timing !== 'upcoming')
  const {
    birds: catalogBirds,
    isLoading: birdSearchLoading,
    error: birdCatalogError,
  } = useBirdSearch(getBirds, birdSearch, canEditBirdCounts)
  const availableBirds = catalogBirds.filter(
    (bird) => !draftBirds.some((selected) => selected.birdId === bird.id),
  )
  const navigationNotice =
    typeof location.state === 'object' && location.state !== null
      ? (location.state as { updatedCompetitionName?: string; createdTeamName?: string })
      : null

  async function handlePublish() {
    if (competition === null || competition.status !== 'DRAFT' || isPublishing) return

    setPublishError('')
    setIsPublishing(true)
    try {
      await updateCompetition(competition.id, {
        name: competition.name,
        startDate: competition.startDate,
        endDate: competition.endDate,
        status: 'PUBLISHED',
      })
      setPublishSucceeded(true)
      setReloadKey((key) => key + 1)
    } catch (requestError) {
      setPublishError(getPublishErrorMessage(requestError))
    } finally {
      setIsPublishing(false)
    }
  }

  async function handleCreateInvitation() {
    if (!myTeam || validCompetitionId === null || isCreatingInvitation) return

    setInvitationError('')
    setCopyMessage('')
    setCopyError('')
    setIsCreatingInvitation(true)
    try {
      const response = await createTeamInvitation(myTeam.teamId, validCompetitionId)
      setInvitation(response)
    } catch (requestError) {
      setInvitationError(getInvitationErrorMessage(requestError))
    } finally {
      setIsCreatingInvitation(false)
    }
  }

  async function handleCopyInvitation() {
    if (!invitation) return

    setCopyMessage('')
    setCopyError('')
    try {
      await navigator.clipboard.writeText(invitation.invitationLink)
      setCopyMessage('Посилання скопійовано.')
    } catch {
      setCopyError('Не вдалося скопіювати посилання. Скопіюйте його вручну.')
    }
  }

  function handleSelectBird(bird: Bird) {
    if (draftBirds.some((selected) => selected.birdId === bird.id)) return
    setDraftBirds((current) => [...current, {
      birdId: bird.id,
      nameUk: bird.nameUk,
      nameLatin: bird.nameLatin,
      count: 0,
      quantity: '',
    }])
    setBirdCountError('')
  }

  function handleRemoveBird(birdId: number) {
    setDraftBirds((current) => current.filter((bird) => bird.birdId !== birdId))
    setBirdCountError('')
  }

  async function handleSaveBirdCounts() {
    if (!myTeam || validCompetitionId === null || isSavingBirdCounts) return
    const birds: { birdId: number; quantity: number }[] = []
    for (const bird of draftBirds) {
      const rawQuantity = bird.quantity.trim()
      const quantity = Number(rawQuantity)
      if (!/^(0|[1-9]\d*)$/.test(rawQuantity) || !Number.isSafeInteger(quantity)
        || quantity > 2_147_483_647) {
        setBirdCountError(`Введіть для «${bird.nameUk}» ціле число від 0 до 2 147 483 647.`)
        return
      }
      birds.push({ birdId: bird.birdId, quantity })
    }

    setBirdCountError('')
    setBirdCountMessage('')
    setIsSavingBirdCounts(true)
    try {
      const synchronized = await synchronizeTeamBirdCounts(
        myTeam.teamId,
        validCompetitionId,
        birds,
      )
      setMyTeam((current) => current
        ? { ...current, birdCounts: synchronized }
        : current)
      setBirdSearch('')
      setBirdCountMessage('Список птахів команди збережено.')
    } catch (requestError) {
      setBirdCountError(getBirdCountErrorMessage(requestError))
    } finally {
      setIsSavingBirdCounts(false)
    }
  }

  return (
    <section className="competition-details" aria-label="Деталі змагання">
      <Link className="back-link" to="/competitions">
        ← До списку змагань
      </Link>

      {publishSucceeded && (
        <p className="success-message" role="status">
          Змагання успішно опубліковане.
        </p>
      )}

      {loading && (
        <p className="page-message" role="status">
          Завантажуємо змагання…
        </p>
      )}

      {!loading && notFound && (
        <div className="page-message">
          <p className="welcome__eyebrow">404</p>
          <h1 className="competitions-page__title" id="competition-details-title">
            Змагання не знайдено
          </h1>
          <p>Перевірте адресу або поверніться до списку змагань.</p>
        </div>
      )}

      {!loading && !notFound && error !== null && (
        <div className="page-message page-message--error" role="alert">
          <p>{getLoadErrorMessage(error)}</p>
          <button className="text-button" type="button" onClick={() => setReloadKey((key) => key + 1)}>
            Спробувати ще раз
          </button>
        </div>
      )}

      {!loading && !notFound && error === null && competition !== null && timing !== null && (
        <article className="competition-detail-card">
          {typeof navigationNotice?.updatedCompetitionName === 'string' && (
            <p className="success-message" role="status">
              Зміни змагання «{navigationNotice.updatedCompetitionName}» збережено.
            </p>
          )}
          {typeof navigationNotice?.createdTeamName === 'string' && (
            <p className="success-message" role="status">
              Команду «{navigationNotice.createdTeamName}» успішно створено.
            </p>
          )}
          <p className="welcome__eyebrow">Деталі змагання</p>
          <div className="competition-card__heading">
            <h1 className="competition-detail-card__title" id="competition-details-title">
              {competition.name}
            </h1>
            <span className={`status-badge status-badge--${timing}`}>
              {getCompetitionTimingLabel(timing)}
            </span>
          </div>
          <dl className="competition-info">
            <div>
              <dt>Початок</dt>
              <dd>{formatCompetitionDate(competition.startDate)}</dd>
            </div>
            <div>
              <dt>Завершення</dt>
              <dd>{formatCompetitionDate(competition.endDate)}</dd>
            </div>
            <div>
              <dt>Стан публікації</dt>
              <dd>{competition.status === 'PUBLISHED' ? 'Опубліковане' : 'Чернетка'}</dd>
            </div>
          </dl>
          {currentUser?.role === 'ADMIN' && (
            <Link
              className="primary-link competition-edit-link"
              to={`/competitions/${competition.id}/edit`}
            >
              Редагувати
            </Link>
          )}
          {currentUser?.role === 'ADMIN' && competition.status === 'DRAFT' && (
            <div className="competition-publish">
              {publishError && <p className="auth-form__error" role="alert">{publishError}</p>}
              <button
                className="primary-link competition-publish__button"
                disabled={isPublishing}
                onClick={handlePublish}
                type="button"
              >
                {isPublishing ? 'Публікуємо…' : 'Опублікувати'}
              </button>
            </div>
          )}
          {teamLoading && currentUser && (
            <p className="competition-my-team__loading" role="status">
              Перевіряємо вашу команду…
            </p>
          )}
          {!teamLoading && teamError !== null && currentUser && (
            <div className="page-message page-message--error competition-my-team__error" role="alert">
              <p>Не вдалося перевірити вашу команду. Спробуйте ще раз.</p>
              <button
                className="text-button"
                type="button"
                onClick={() => setReloadKey((key) => key + 1)}
              >
                Спробувати ще раз
              </button>
            </div>
          )}
          {!teamLoading && teamError === null && myTeam && (
            <section className="competition-my-team" aria-labelledby="competition-my-team-title">
              <div className="competition-my-team__heading">
                <h2 id="competition-my-team-title">Ваша команда</h2>
                {(myTeam.role === 'USER' || myTeam.role === 'ADMIN') && (
                  <button
                    className="competition-my-team__invite-button"
                    disabled={isCreatingInvitation}
                    onClick={handleCreateInvitation}
                    type="button"
                  >
                    {isCreatingInvitation ? 'Запитуємо посилання…' : 'Запросити учасників'}
                  </button>
                )}
              </div>
              <dl className="competition-info">
                <div>
                  <dt>Назва</dt>
                  <dd>{myTeam.teamName}</dd>
                </div>
                {myTeam.region && (
                  <div>
                    <dt>Регіон</dt>
                    <dd>{myTeam.region.name}</dd>
                  </div>
                )}
                <div>
                  <dt>Ваша роль</dt>
                  <dd>{myTeam.role === 'USER' ? 'Користувач' : 'Адміністратор'}</dd>
                </div>
              </dl>
              {draftBirds.length > 0 && (
                <ul className="team-bird-counts" aria-label="Птахи команди">
                  {draftBirds.map((bird) => (
                    <li className="team-bird-counts__item" key={bird.birdId}>
                      <div className="team-bird-counts__names">
                        <strong>{bird.nameUk}</strong>
                        <span>{bird.nameLatin}</span>
                      </div>
                      <input
                        id={`team-bird-${bird.birdId}`}
                        aria-label={`Кількість: ${bird.nameUk}`}
                        aria-describedby="team-bird-counts-help"
                        inputMode="numeric"
                        min="0"
                        max="2147483647"
                        step="1"
                        type="number"
                        value={bird.quantity}
                        disabled={!canEditBirdCounts || isSavingBirdCounts}
                        onChange={(event) => setDraftBirds((current) => current.map((item) =>
                          item.birdId === bird.birdId
                            ? { ...item, quantity: event.target.value }
                            : item))}
                      />
                      <button
                        aria-label={`Прибрати «${bird.nameUk}» зі списку`}
                        className="text-button team-bird-counts__delete"
                        type="button"
                        disabled={!canEditBirdCounts || isSavingBirdCounts}
                        onClick={() => handleRemoveBird(bird.birdId)}
                      >
                        Прибрати
                      </button>
                    </li>
                  ))}
                </ul>
              )}
              <section className="team-bird-count-form" aria-labelledby="team-bird-count-form-title">
                <h3 id="team-bird-count-form-title">Редагувати список птахів</h3>
                {!canEditBirdCounts && (
                  <p id="team-bird-counts-help">
                    Редагування стане доступним після початку змагання.
                  </p>
                )}
                {canEditBirdCounts && (
                  <>
                    <p id="team-bird-counts-help">
                      Вкажіть підсумкову кількість; прибирання птаха видалить його зі списку після збереження.
                    </p>
                    <BirdSearchField
                      id="team-bird-search"
                      onChange={setBirdSearch}
                      value={birdSearch}
                    />
                    {birdSearchLoading && <p role="status">Завантажуємо каталог…</p>}
                    {birdCatalogError !== null && (
                      <p className="auth-form__error" role="alert">
                        Не вдалося завантажити каталог птахів.
                      </p>
                    )}
                    {!birdSearchLoading && birdCatalogError === null && availableBirds.length === 0 && (
                      <p>
                        {draftBirds.length > 0
                          ? 'Усі птахи з цього каталогу вже є у списку.'
                          : 'Каталог птахів порожній.'}
                      </p>
                    )}
                    {availableBirds.length > 0 && (
                      <ul className="team-bird-count-form__options" aria-label="Доступні птахи">
                        {availableBirds.map((bird) => (
                          <li key={bird.id}>
                            <span>
                              <strong>{bird.nameUk}</strong>
                              <em>{bird.nameLatin}</em>
                            </span>
                            <button
                              aria-label={`Додати «${bird.nameUk}» до списку`}
                              className="text-button"
                              disabled={isSavingBirdCounts}
                              onClick={() => handleSelectBird(bird)}
                              type="button"
                            >
                              Додати
                            </button>
                          </li>
                        ))}
                      </ul>
                    )}
                  </>
                )}
                <button
                  className="competition-my-team__invite-button"
                  type="button"
                  disabled={!canEditBirdCounts || isSavingBirdCounts}
                  onClick={handleSaveBirdCounts}
                >
                  {isSavingBirdCounts ? 'Зберігаємо…' : 'Зберегти список'}
                </button>
              </section>
              {birdCountError && <p className="auth-form__error" role="alert">{birdCountError}</p>}
              {birdCountMessage && <p className="success-message" role="status">{birdCountMessage}</p>}
              {invitationError && <p className="auth-form__error" role="alert">{invitationError}</p>}
              {invitation && (
                <div className="competition-invitation">
                  <p className="competition-invitation__label">Посилання для учасників:</p>
                  <a
                    className="competition-invitation__link"
                    href={invitation.invitationLink}
                  >
                    {invitation.invitationLink}
                  </a>
                  <p className="competition-invitation__expiration">
                    Дійсне до: {formatInvitationExpiration(invitation.expiresAt)}
                  </p>
                  <button
                    className="text-button competition-invitation__copy"
                    onClick={handleCopyInvitation}
                    type="button"
                  >
                    Скопіювати
                  </button>
                  {copyMessage && <p className="success-message" role="status">{copyMessage}</p>}
                  {copyError && <p className="auth-form__error" role="alert">{copyError}</p>}
                </div>
              )}
            </section>
          )}
          {currentUser && competition.status === 'PUBLISHED'
            && !teamLoading && teamError === null && !myTeam && (
            <Link
              className="primary-link competition-team-link"
              to={`/competitions/${competition.id}/teams/new`}
            >
              Створити команду
            </Link>
          )}
        </article>
      )}
    </section>
  )
}
