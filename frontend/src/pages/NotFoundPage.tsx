import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <section className="not-found" aria-labelledby="not-found-title">
      <p className="welcome__eyebrow">Помилка 404</p>
      <h1 id="not-found-title">Сторінку не знайдено</h1>
      <p>Схоже, за цією адресою нічого немає.</p>
      <Link className="home-link" to="/">
        Повернутися на головну
      </Link>
    </section>
  )
}