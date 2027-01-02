// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Bird } from '../api/birdsApi'
import type { Competition } from '../api/competitionsApi'
import type { MyTeam } from '../api/teamsApi'
import { ApiError } from '../api/apiError'
import CompetitionDetailsPage from './CompetitionDetailsPage'

vi.mock('../auth/AuthContext', () => ({
  useAuth: vi.fn(),
}))

vi.mock('../api/competitionsApi', () => ({
  getCompetition: vi.fn(),
  updateCompetition: vi.fn(),
}))

vi.mock('../api/birdsApi', () => ({
  getBirds: vi.fn(),
}))

vi.mock('../api/teamsApi', () => ({
  createTeamInvitation: vi.fn(),
  getMyTeam: vi.fn(),
  synchronizeTeamBirdCounts: vi.fn(),
}))

import { getBirds } from '../api/birdsApi'
import { getCompetition } from '../api/competitionsApi'
import { useAuth } from '../auth/AuthContext'
import { getMyTeam, synchronizeTeamBirdCounts } from '../api/teamsApi'

const competition: Competition = {
  id: 11,
  name: 'Весняне змагання',
  startDate: '2020-01-01',
  endDate: '2030-12-31',
  status: 'PUBLISHED',
}

const birdCount = {
  birdId: 7,
  nameUk: 'Синиця звичайна',
  nameLatin: 'Parus major',
  count: 5,
}

const myTeam: MyTeam = {
  teamId: 3,
  teamName: 'Спостерігачі',
  region: null,
  role: 'USER',
  birdCounts: [birdCount],
}

const birdCatalog: Bird[] = [
  { id: 7, nameUk: 'Синиця звичайна', nameLatin: 'Parus major' },
  { id: 8, nameUk: 'Синиця блакитна', nameLatin: 'Cyanistes caeruleus' },
  { id: 9, nameUk: 'Лелека білий', nameLatin: 'Ciconia ciconia' },
]

function renderPage(team: MyTeam = myTeam, competitionData = competition) {
  vi.mocked(getCompetition).mockResolvedValue(competitionData)
  vi.mocked(getMyTeam).mockResolvedValue(team)
  return render(
    <MemoryRouter initialEntries={['/competitions/11']}>
      <Routes>
        <Route path="/competitions/:id" element={<CompetitionDetailsPage />} />
      </Routes>
    </MemoryRouter>,
  )
}

function addButton(name: string) {
  return screen.findByRole('button', { name: `Додати «${name}» до списку` })
}

describe('CompetitionDetailsPage team bird counts', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(useAuth).mockReturnValue({
      currentUser: { id: 4, email: 'captain@example.com', role: 'USER' },
      isLoading: false,
      isAuthenticated: true,
      register: vi.fn(),
      login: vi.fn(),
      logout: vi.fn(),
    })
    vi.mocked(getCompetition).mockResolvedValue(competition)
    vi.mocked(getMyTeam).mockResolvedValue(myTeam)
    vi.mocked(getBirds).mockImplementation(async (search) => search
      ? birdCatalog.filter((bird) => bird.nameUk.startsWith(search))
      : birdCatalog)
    vi.mocked(synchronizeTeamBirdCounts).mockImplementation(
      async (_teamId, _competitionId, birds) => birds.map((item) => {
        const catalogBird = birdCatalog.find((bird) => bird.id === item.birdId)!
        return {
          birdId: item.birdId,
          nameUk: catalogBird.nameUk,
          nameLatin: catalogBird.nameLatin,
          count: item.quantity,
        }
      }),
    )
  })

  it('renders counts from the backend and no bird rows when the list is empty', async () => {
    const { unmount } = renderPage()
    expect(await screen.findByText('Синиця звичайна')).toBeInTheDocument()
    expect(screen.getByText('Parus major')).toBeInTheDocument()
    expect(screen.getByRole('spinbutton', { name: 'Кількість: Синиця звичайна' })).toHaveValue(5)

    unmount()
    renderPage({ ...myTeam, birdCounts: [] })
    await screen.findByText('Спостерігачі')
    expect(screen.queryByRole('list', { name: 'Птахи команди' })).not.toBeInTheDocument()
  })

  it('loads the full catalog, locally selects multiple birds and prevents duplicates', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Спостерігачі')
    await screen.findByRole('button', { name: 'Додати «Синиця блакитна» до списку' })
    expect(getBirds).toHaveBeenCalledWith(undefined)
    await user.click(await addButton('Синиця блакитна'))
    expect(await screen.findByText('Синиця блакитна')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Додати «Синиця блакитна» до списку' }))
      .not.toBeInTheDocument()
    await user.click(await addButton('Лелека білий'))
    expect(screen.getByText('Ciconia ciconia')).toBeInTheDocument()
    expect(synchronizeTeamBirdCounts).not.toHaveBeenCalled()
  })

  it('uses the shared debounced Ukrainian prefix search', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Спостерігачі')
    await user.type(screen.getByRole('searchbox', { name: 'Пошук за українською назвою' }), 'Лел')

    await waitFor(() => expect(getBirds).toHaveBeenLastCalledWith('Лел'))
    expect(await screen.findByRole('button', { name: 'Додати «Лелека білий» до списку' }))
      .toBeInTheDocument()
  })

  it('submits existing final counts together with newly selected birds', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Спостерігачі')
    fireEvent.change(
      await screen.findByRole('spinbutton', { name: 'Кількість: Синиця звичайна' }),
      { target: { value: '12' } },
    )
    await user.click(await addButton('Синиця блакитна'))
    fireEvent.change(
      await screen.findByRole('spinbutton', { name: 'Кількість: Синиця блакитна' }),
      { target: { value: '4' } },
    )

    await user.click(screen.getByRole('button', { name: 'Зберегти список' }))
    await waitFor(() => expect(synchronizeTeamBirdCounts).toHaveBeenCalledWith(3, 11, [
      { birdId: 7, quantity: 12 },
      { birdId: 8, quantity: 4 },
    ]))
  })

  it('sends one complete final-state request after local editing and removal', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Спостерігачі')
    await user.click(await addButton('Синиця блакитна'))

    const originalQuantity = await screen.findByRole('spinbutton', { name: 'Кількість: Синиця звичайна' })
    fireEvent.change(originalQuantity, { target: { value: '0' } })
    const newQuantity = await screen.findByRole('spinbutton', { name: 'Кількість: Синиця блакитна' })
    fireEvent.change(newQuantity, { target: { value: '3' } })
    await user.click(screen.getByRole('button', { name: 'Прибрати «Синиця звичайна» зі списку' }))
    expect(synchronizeTeamBirdCounts).not.toHaveBeenCalled()

    await user.click(screen.getByRole('button', { name: 'Зберегти список' }))
    await waitFor(() => expect(synchronizeTeamBirdCounts).toHaveBeenCalledTimes(1))
    expect(synchronizeTeamBirdCounts).toHaveBeenCalledWith(3, 11, [
      { birdId: 8, quantity: 3 },
    ])
    expect(await screen.findByRole('status')).toHaveTextContent('збережено')
    expect(screen.queryByRole('spinbutton', { name: 'Кількість: Синиця звичайна' }))
      .not.toBeInTheDocument()
    expect(screen.getByRole('spinbutton', { name: 'Кількість: Синиця блакитна' })).toHaveValue(3)
  })

  it('sends zero as a retained count and an empty array when all birds are removed', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Спостерігачі')
    fireEvent.change(
      await screen.findByRole('spinbutton', { name: 'Кількість: Синиця звичайна' }),
      { target: { value: '0' } },
    )
    await user.click(screen.getByRole('button', { name: 'Зберегти список' }))
    await waitFor(() => expect(synchronizeTeamBirdCounts).toHaveBeenLastCalledWith(3, 11, [
      { birdId: 7, quantity: 0 },
    ]))

    await user.click(screen.getByRole('button', { name: 'Прибрати «Синиця звичайна» зі списку' }))
    await user.click(screen.getByRole('button', { name: 'Зберегти список' }))
    await waitFor(() => expect(synchronizeTeamBirdCounts).toHaveBeenLastCalledWith(3, 11, []))
  })

  it('validates quantities and prevents resubmission while saving', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Спостерігачі')
    fireEvent.change(
      await screen.findByRole('spinbutton', { name: 'Кількість: Синиця звичайна' }),
      { target: { value: '-1' } },
    )
    await user.click(screen.getByRole('button', { name: 'Зберегти список' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('ціле число від 0')
    expect(synchronizeTeamBirdCounts).not.toHaveBeenCalled()

    let finishRequest!: (counts: typeof myTeam.birdCounts) => void
    vi.mocked(synchronizeTeamBirdCounts).mockImplementationOnce(
      () => new Promise((resolve) => { finishRequest = resolve }),
    )
    fireEvent.change(
      screen.getByRole('spinbutton', { name: 'Кількість: Синиця звичайна' }),
      { target: { value: '4' } },
    )
    await user.click(screen.getByRole('button', { name: 'Зберегти список' }))
    expect(await screen.findByRole('button', { name: 'Зберігаємо…' })).toBeDisabled()
    expect(synchronizeTeamBirdCounts).toHaveBeenCalledTimes(1)
    finishRequest([{ ...birdCount, count: 4 }])
    await screen.findByRole('status')
  })

  it('keeps the draft after a batch request error', async () => {
    const user = userEvent.setup()
    vi.mocked(synchronizeTeamBirdCounts).mockRejectedValueOnce(new ApiError(400, 'Invalid'))
    renderPage()
    await screen.findByText('Спостерігачі')
    await user.click(screen.getByRole('button', { name: 'Зберегти список' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Перевірте список птахів')
    expect(screen.getByText('Синиця звичайна')).toBeInTheDocument()
  })

  it('disables bird editing and submission before the competition starts', async () => {
    const preStartCompetition = {
      ...competition,
      startDate: '2031-01-01',
      endDate: '2031-12-31',
    }
    renderPage({ ...myTeam, birdCounts: [] }, preStartCompetition)
    await screen.findByText('Редагування стане доступним після початку змагання.')
    expect(screen.queryByRole('searchbox', { name: 'Пошук за українською назвою' }))
      .not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Зберегти список' })).toBeDisabled()
    expect(synchronizeTeamBirdCounts).not.toHaveBeenCalled()
  })
})
