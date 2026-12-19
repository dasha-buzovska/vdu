import { useState, type FormEvent } from 'react'
import { ApiError, ApiNetworkError } from '../api/apiError'

export interface CompetitionFormValues {
  name: string
  startDate: string
  endDate: string
}

type CompetitionFormErrors = Partial<Record<keyof CompetitionFormValues, string>>

interface CompetitionFormProps {
  initialValues: CompetitionFormValues
  submitLabel: string
  submittingLabel: string
  onSubmit: (values: CompetitionFormValues) => Promise<void>
}

function getSaveErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Створювати або редагувати змагання може лише адміністратор.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Змагання не знайдено. Поверніться до списку та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 400) {
    if (error.message.includes('End date must be on or after start date')) {
      return 'Дата завершення не може бути раніше дати початку.'
    }
    return error.message.startsWith('Request failed')
      ? 'Перевірте назву та дати змагання.'
      : `Перевірте дані форми: ${error.message}`
  }
  return 'Не вдалося зберегти змагання. Спробуйте ще раз.'
}

export default function CompetitionForm({
  initialValues,
  submitLabel,
  submittingLabel,
  onSubmit,
}: CompetitionFormProps) {
  const [values, setValues] = useState(initialValues)
  const [fieldErrors, setFieldErrors] = useState<CompetitionFormErrors>({})
  const [errorMessage, setErrorMessage] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)

  function updateField(field: keyof CompetitionFormValues, value: string) {
    setValues((current) => ({ ...current, [field]: value }))
    setFieldErrors((current) => ({
      ...current,
      [field]: undefined,
      ...(field === 'startDate' || field === 'endDate' ? { endDate: undefined } : {}),
    }))
    setErrorMessage('')
  }

  function validate(): CompetitionFormErrors {
    const errors: CompetitionFormErrors = {}
    if (!values.name.trim()) {
      errors.name = 'Введіть назву змагання.'
    } else if (values.name.trim().length > 255) {
      errors.name = 'Назва не може бути довшою за 255 символів.'
    }

    if (!values.startDate) {
      errors.startDate = 'Вкажіть дату початку.'
    }
    if (!values.endDate) {
      errors.endDate = 'Вкажіть дату завершення.'
    } else if (values.startDate && values.endDate < values.startDate) {
      errors.endDate = 'Дата завершення не може бути раніше дати початку.'
    }
    return errors
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setErrorMessage('')

    const errors = validate()
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) return

    setIsSubmitting(true)
    try {
      await onSubmit({
        name: values.name.trim(),
        startDate: values.startDate,
        endDate: values.endDate,
      })
    } catch (error) {
      setErrorMessage(getSaveErrorMessage(error))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <form className="auth-form competition-form" noValidate onSubmit={handleSubmit}>
      <label htmlFor="competition-name">Назва</label>
      <input
        autoComplete="off"
        aria-describedby={fieldErrors.name ? 'competition-name-error' : undefined}
        aria-invalid={Boolean(fieldErrors.name)}
        id="competition-name"
        maxLength={255}
        name="name"
        onChange={(event) => updateField('name', event.target.value)}
        required
        type="text"
        value={values.name}
      />
      {fieldErrors.name && (
        <span className="form-field-error" id="competition-name-error">
          {fieldErrors.name}
        </span>
      )}

      <label htmlFor="competition-start-date">Дата початку</label>
      <input
        aria-describedby={fieldErrors.startDate ? 'competition-start-date-error' : undefined}
        aria-invalid={Boolean(fieldErrors.startDate)}
        id="competition-start-date"
        name="startDate"
        onChange={(event) => updateField('startDate', event.target.value)}
        required
        type="date"
        value={values.startDate}
      />
      {fieldErrors.startDate && (
        <span className="form-field-error" id="competition-start-date-error">
          {fieldErrors.startDate}
        </span>
      )}

      <label htmlFor="competition-end-date">Дата завершення</label>
      <input
        aria-describedby={fieldErrors.endDate ? 'competition-end-date-error' : undefined}
        aria-invalid={Boolean(fieldErrors.endDate)}
        id="competition-end-date"
        name="endDate"
        onChange={(event) => updateField('endDate', event.target.value)}
        required
        type="date"
        value={values.endDate}
      />
      {fieldErrors.endDate && (
        <span className="form-field-error" id="competition-end-date-error">
          {fieldErrors.endDate}
        </span>
      )}

      {errorMessage && (
        <p className="auth-form__error" role="alert">
          {errorMessage}
        </p>
      )}

      <button disabled={isSubmitting} type="submit">
        {isSubmitting ? submittingLabel : submitLabel}
      </button>
    </form>
  )
}
