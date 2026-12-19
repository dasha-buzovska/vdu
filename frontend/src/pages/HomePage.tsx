import { Link } from 'react-router-dom'

export default function HomePage() {
  return (
    <section className="welcome" aria-labelledby="welcome-title">
      <p className="welcome__eyebrow">Платформа спостереження за птахами</p>
      <h1 id="welcome-title">VDU — Великий день України</h1>
      <p className="welcome__message">
        Вітаємо! Відкривайте для себе птахів України та долучайтеся до спільних
        спостережень.
      </p>
      <Link className="primary-link" to="/competitions">
        Переглянути змагання
      </Link>
    </section>
  )
}