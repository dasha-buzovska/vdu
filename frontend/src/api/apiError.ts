export interface ApiErrorDetails {
  title?: string
  detail?: string
}

export class ApiError extends Error {
  readonly status: number
  readonly details?: ApiErrorDetails

  constructor(
    status: number,
    message: string,
    details?: ApiErrorDetails,
  ) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.details = details
  }
}

export class ApiNetworkError extends Error {
  constructor() {
    super('Network request failed. Please check your connection and try again.')
    this.name = 'ApiNetworkError'
  }
}
