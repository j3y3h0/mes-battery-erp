import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router'
import { useLogin } from '../../api/auth'

export function LoginPage() {
  const navigate = useNavigate()
  const login = useLogin()
  const [username, setUsername] = useState('admin')
  const [password, setPassword] = useState('admin123')

  const submit = (event: FormEvent) => {
    event.preventDefault()
    login.mutate(
      { username, password },
      {
        onSuccess: () => navigate('/'),
      },
    )
  }

  return (
    <main className="login">
      <form className="login-card" onSubmit={submit}>
        <h1>Battery ERP</h1>
        <label>
          아이디
          <input value={username} onChange={(event) => setUsername(event.target.value)} autoComplete="username" />
        </label>
        <label>
          비밀번호
          <input
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            autoComplete="current-password"
          />
        </label>
        {login.error && <p className="error">{login.error.message}</p>}
        <button type="submit" disabled={login.isPending}>
          로그인
        </button>
      </form>
    </main>
  )
}
