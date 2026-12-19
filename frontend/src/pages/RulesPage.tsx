import { useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'

type RulesNavigationState = {
  returnTo: string
  formValues?: {
    name: string
    regionId: string
    agreedToRules: boolean
  }
}

function getNavigationState(state: unknown): RulesNavigationState | null {
  if (typeof state !== 'object' || state === null) return null
  const value = state as RulesNavigationState
  if (
    typeof value.returnTo !== 'string' ||
    !value.returnTo.startsWith('/') ||
    value.returnTo.startsWith('//')
  ) return null
  return value
}

export default function RulesPage() {
  const location = useLocation()
  const [markdown, setMarkdown] = useState('')
  const [isLoading, setIsLoading] = useState(true)
  const [hasError, setHasError] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)
  const navigationState = getNavigationState(location.state)

  useEffect(() => {
    const controller = new AbortController()
    setIsLoading(true)
    setHasError(false)

    fetch(`${import.meta.env.BASE_URL}competition-rules.md`, { signal: controller.signal })
      .then((response) => {
        if (!response.ok) throw new Error('Rules document could not be loaded')
        return response.text()
      })
      .then((content) => setMarkdown(content))
      .catch((error: unknown) => {
        if (!(error instanceof DOMException && error.name === 'AbortError')) setHasError(true)
      })
      .finally(() => {
        if (!controller.signal.aborted) setIsLoading(false)
      })

    return () => controller.abort()
  }, [reloadKey])

  return (
    <section className="rules-page" aria-labelledby="rules-title">
      {navigationState && (
        <Link
          className="back-link"
          to={navigationState.returnTo}
          state={navigationState.formValues}
        >
          ← Повернутися до створення команди
        </Link>
      )}
      <h1 id="rules-title">Правила змагання</h1>
      {isLoading && <p className="page-message" role="status">Завантажуємо правила…</p>}
      {!isLoading && hasError && (
        <div className="page-message page-message--error" role="alert">
          <p>Не вдалося завантажити правила. Перевірте підключення та спробуйте ще раз.</p>
          <button className="text-button" type="button" onClick={() => setReloadKey((key) => key + 1)}>
            Спробувати ще раз
          </button>
        </div>
      )}
      {!isLoading && !hasError && (
        markdown.trim() ? (
          <article className="rules-document">
            <ReactMarkdown remarkPlugins={[remarkGfm]}>{markdown}</ReactMarkdown>
          </article>
        ) : (
          <p className="page-message">Офіційні правила ще не опубліковані.</p>
        )
      )}
    </section>
  )
}
