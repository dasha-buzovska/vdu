// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Bird } from '../api/birdsApi'
import type { BirdCountItem, TeamInvitationDetails } from '../api/teamsApi'
import ParticipantPage from './ParticipantPage'

vi.mock('../api/birdsApi', () => ({
  getBirds: vi.fn(),
}))

vi.mock('../api/teamsApi', () => ({
  addBirdCounts: vi.fn(),
  getTeamInvitationDetails: vi.fn(),
}))

import { getBirds } from '../api/birdsApi'
import { addBirdCounts, getTeamInvitationDetails } from '../api/teamsApi'

const sampleBirds: Bird[] = [
  { id: 1, nameUk: 'Синиця звичайна', nameLatin: 'Parus major' },
  { id: 2, nameUk: 'Лелека білий', nameLatin: 'Ciconia ciconia' },
]

const invitationDetails: TeamInvitationDetails = {
  teamId: 7,
  teamName: 'Спостерігачі',
  competitionId: 11,
  competitionName: 'Весняне змагання',
  startDate: '2026-12-27',
  endDate: '2026-12-27',
  status: 'IN_PROGRESS',
  expiresAt: '2026-12-28T00:00:00Z',
}

function renderPage(details: TeamInvitationDetails = invitationDetails) {
  vi.mocked(getTeamInvitationDetails).mockResolvedValue(details)
  return render(
    <MemoryRouter initialEntries={['/join/participant-token']}>
      <Routes>
        <Route path="/join/:token" element={<ParticipantPage />} />
      </Routes>
    </MemoryRouter>,
  )
}

describe('ParticipantPage', () => {
  afterEach(cleanup)

  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getTeamInvitationDetails).mockResolvedValue(invitationDetails)
    vi.mocked(getBirds).mockResolvedValue(sampleBirds)
    vi.mocked(addBirdCounts).mockResolvedValue({
      birds: [{
        birdId: 1,
        addedQuantity: 3,
        totalCount: 3,
      }],
    })
  })

  it('shows the not-started state without loading birds or requiring authentication', async () => {
    renderPage({ ...invitationDetails, status: 'NOT_STARTED' })

    expect(await screen.findByText(/Додавання птахів буде доступне/)).toBeInTheDocument()
    expect(screen.getByText('Спостерігачі')).toBeInTheDocument()
    expect(screen.queryByRole('textbox', { name: /Пошук за українською назвою/ })).not.toBeInTheDocument()
    expect(getBirds).not.toHaveBeenCalled()
    expect(screen.queryByRole('link', { name: 'Увійти' })).not.toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Реєстрація' })).not.toBeInTheDocument()
  })

  it('shows the finished state without catalog or quantity controls', async () => {
    renderPage({ ...invitationDetails, status: 'FINISHED' })

    expect(await screen.findByText('Посилання більше неактивне, конкурс минув.')).toBeInTheDocument()
    expect(getBirds).not.toHaveBeenCalled()
    expect(screen.queryByRole('button', { name: 'Надіслати кількість' })).not.toBeInTheDocument()
  })

  it('loads the public bird list and searches by Ukrainian-name prefix', async () => {
    vi.mocked(getBirds).mockImplementation(async (search) =>
      search ? sampleBirds.filter((bird) => bird.nameUk.toLowerCase().startsWith(search.toLowerCase())) : sampleBirds,
    )
    const user = userEvent.setup()
    renderPage()

    expect(await screen.findByText('Синиця звичайна')).toBeInTheDocument()
    expect(screen.getByText('Лелека білий')).toBeInTheDocument()
    expect(getBirds).toHaveBeenCalledWith('')

    await user.type(screen.getByRole('searchbox', { name: 'Пошук за українською назвою' }), 'Сини')
    await waitFor(() => expect(getBirds).toHaveBeenLastCalledWith('Сини'))
    expect(await screen.findByText('Синиця звичайна')).toBeInTheDocument()
    await waitFor(() => expect(screen.queryByText('Лелека білий')).not.toBeInTheDocument())
  })

  it('submits positive integer quantities, clears successful inputs, and confirms submission', async () => {
    const user = userEvent.setup()
    renderPage()

    const quantity = await screen.findByRole('spinbutton', { name: 'Кількість: Синиця звичайна' })
    await user.type(quantity, '3')
    await user.click(screen.getByRole('button', { name: 'Надіслати кількість' }))

    await waitFor(() => expect(addBirdCounts).toHaveBeenCalledWith(
      'participant-token',
      invitationDetails.teamId,
      invitationDetails.competitionId,
      [{ birdId: 1, quantity: 3 }],
    ))
    expect(await screen.findByRole('status')).toHaveTextContent('Кількість успішно додано.')
    expect(quantity).toHaveValue(null)
  })

  it('rejects decimals and reports API failures without clearing the entered quantity', async () => {
    const user = userEvent.setup()
    renderPage()

    const quantity = await screen.findByRole('spinbutton', { name: 'Кількість: Синиця звичайна' })
    fireEvent.change(quantity, { target: { value: '1.5' } })
    await user.click(screen.getByRole('button', { name: 'Надіслати кількість' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('ціле число')
    expect(addBirdCounts).not.toHaveBeenCalled()

    fireEvent.change(quantity, { target: { value: '2' } })
    vi.mocked(addBirdCounts).mockRejectedValueOnce(new Error('network error'))
    await user.click(screen.getByRole('button', { name: 'Надіслати кількість' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося додати кількість')
    expect(quantity).toHaveValue(2)
  })

  it('disables submission while requests are pending and sends marked birds together', async () => {
    const user = userEvent.setup()
    let finishRequest: (() => void) | undefined
    vi.mocked(addBirdCounts).mockImplementationOnce(() => new Promise((resolve) => {
      finishRequest = () => resolve({ birds: [
        { birdId: 1, addedQuantity: 1, totalCount: 1 },
        { birdId: 2, addedQuantity: 2, totalCount: 2 },
      ] })
    }))
    renderPage()

    await user.type(await screen.findByRole('spinbutton', { name: 'Кількість: Синиця звичайна' }), '1')
    await user.type(screen.getByRole('spinbutton', { name: 'Кількість: Лелека білий' }), '2')
    await user.click(screen.getByRole('button', { name: 'Надіслати кількість' }))

    const pendingButton = await screen.findByRole('button', { name: 'Надсилаємо…' })
    expect(pendingButton).toBeDisabled()
    expect(addBirdCounts).toHaveBeenCalledTimes(1)
    expect(addBirdCounts).toHaveBeenCalledWith(
      'participant-token',
      invitationDetails.teamId,
      invitationDetails.competitionId,
      [
        { birdId: 1, quantity: 1 },
        { birdId: 2, quantity: 2 },
      ] satisfies BirdCountItem[],
    )
    finishRequest?.()
    expect(await screen.findByRole('status')).toHaveTextContent('Кількість успішно додано')
  })
})
