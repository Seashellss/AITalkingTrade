const environments = {
  dev: {
    label: 'development',
    baseUrl: 'http://127.0.0.1:8080'
  },
  prod: {
    label: 'production',
    baseUrl: 'https://your-production-api.example.com'
  }
}

const currentEnv = 'dev'
const currentConfig = environments[currentEnv] || environments.dev

module.exports = {
  currentEnv,
  environments,
  ...currentConfig
}
