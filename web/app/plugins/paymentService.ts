import paymentService from '~/services/paymentService'

export default defineNuxtPlugin(() => {
  const config = useRuntimeConfig()

  const service = paymentService({
    apiUrl: `${config.public.apiUrl || apiOrigin()}/payments/`
  })

  return {
    provide: {
      paymentService: service
    }
  }
})
