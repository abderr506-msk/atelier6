import React, { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './style.css'

const champs = 'id nom email role'
const vide = { nom: '', email: '', role: 'MEMBRE', motDePasse: '' }

async function requete(url, { jeton, corps } = {}) {
  const headers = {}
  if (jeton) headers.Authorization = `Bearer ${jeton}`
  if (corps) headers['Content-Type'] = 'application/json'
  const reponse = await fetch(url, { method: corps ? 'POST' : 'GET', headers, body: JSON.stringify(corps) })
  const resultat = await reponse.json().catch(() => null)
  if (!reponse.ok || !resultat) {
    const message = resultat?.message || {
      401: 'Ta session a expiré. Reconnecte-toi.',
      403: 'Tu n’as pas accès à cette opération.',
      502: 'Le serveur démarre. Réessaie dans un instant.',
    }[reponse.status]
    throw Object.assign(new Error(message || 'Le serveur est indisponible.'), { statut: reponse.status })
  }
  if (resultat.errors?.length) throw new Error(resultat.errors[0].message)
  return resultat
}

function Connexion({ connecter }) {
  const [erreur, setErreur] = useState('')
  const [attente, setAttente] = useState(false)
  async function envoyer(event) {
    event.preventDefault()
    const saisie = Object.fromEntries(new FormData(event.currentTarget))
    setAttente(true)
    setErreur('')
    try {
      connecter(await requete('/api/connexion', { corps: saisie }))
    } catch (e) {
      setErreur(e.message)
    } finally {
      setAttente(false)
    }
  }

  return <section className="carte connexion">
    <h1>Connexion</h1>
    <p>Accède à ton espace avec ton adresse e-mail.</p>
    <form onSubmit={envoyer}>
      <label>Adresse e-mail<input name="email" type="email" autoComplete="username" required /></label>
      <label>Mot de passe<input name="motDePasse" type="password" autoComplete="current-password" required /></label>
      {erreur && <p className="erreur" role="alert">{erreur}</p>}
      <button disabled={attente}>{attente ? 'Connexion…' : 'Se connecter'}</button>
    </form>
  </section>
}

function Comptes({ profil, jeton, deconnecter, actualiserProfil }) {
  const [comptes, setComptes] = useState([])
  const [edition, setEdition] = useState(null)
  const [erreur, setErreur] = useState('')
  const [info, setInfo] = useState('')
  const [attente, setAttente] = useState(true)

  async function graphql(query, variables) {
    return (await requete('/graphql', { jeton, corps: { query, variables } })).data
  }
  async function charger() {
    const data = await graphql(`{ comptes { ${champs} } }`)
    setComptes(data.comptes)
  }
  function gererErreur(e) {
    if (e.statut === 401 || e.statut === 403) deconnecter()
    else setErreur(e.message)
  }
  useEffect(() => {
    charger().catch(gererErreur).finally(() => setAttente(false))
  }, [jeton])

  async function executer(action, message) {
    setAttente(true)
    setErreur('')
    setInfo('')
    try {
      await action()
      setEdition(null)
      setInfo(message)
    } catch (e) {
      gererErreur(e)
    } finally {
      setAttente(false)
    }
  }

  function enregistrer(event) {
    event.preventDefault()
    const { id, ...saisie } = edition
    const operation = id
      ? `mutation ($id: ID!, $saisie: SaisieCompte!) { modifierCompte(id: $id, saisie: $saisie) { ${champs} } }`
      : `mutation ($saisie: SaisieCompte!) { creerCompte(saisie: $saisie) { ${champs} } }`
    executer(async () => {
      const data = await graphql(operation, id ? { id, saisie } : { saisie })
      const compte = id ? data.modifierCompte : data.creerCompte
      if (id === String(profil.id)) actualiserProfil(compte)
      setComptes(liste => id ? liste.map(element => element.id === id ? compte : element) : [...liste, compte])
    }, id ? 'Compte modifié.' : 'Compte créé.')
  }

  function supprimer(compte) {
    if (!window.confirm(`Supprimer le compte de ${compte.nom} ?`)) return
    executer(async () => {
      await graphql('mutation ($id: ID!) { supprimerCompte(id: $id) }', { id: compte.id })
      setComptes(liste => liste.filter(element => element.id !== compte.id))
    }, 'Compte supprimé.')
  }

  function champ(event) {
    const { name, value } = event.target
    setEdition({ ...edition, [name]: value })
  }

  return <section className="carte">
    <div className="titre">
      <h2>Comptes utilisateurs</h2>
      <button disabled={attente} onClick={() => { setErreur(''); setInfo(''); setEdition(vide) }}>Nouveau compte</button>
    </div>
    {info && <p className="succes" role="status">{info}</p>}
    {erreur && <p className="erreur" role="alert">{erreur}</p>}
    {edition && <form className="edition" onSubmit={enregistrer}>
      <h3>{edition.id ? 'Modifier le compte' : 'Créer un compte'}</h3>
      <fieldset disabled={attente}>
        <label>Nom<input name="nom" value={edition.nom} onChange={champ} maxLength="100" required /></label>
        <label>Adresse e-mail<input name="email" type="email" value={edition.email} onChange={champ} maxLength="150" required /></label>
        <label>Rôle<select name="role" value={edition.role} onChange={champ} disabled={edition.id === String(profil.id)}>
          <option value="MEMBRE">Membre</option><option value="ADMIN">Administrateur</option>
        </select></label>
        <label>{edition.id ? 'Nouveau mot de passe (facultatif)' : 'Mot de passe'}
          <input name="motDePasse" type="password" autoComplete="new-password" value={edition.motDePasse}
            onChange={champ} minLength="8" maxLength="72" required={!edition.id} />
        </label>
        <div className="actions"><button>Enregistrer</button>
          <button type="button" className="secondaire" onClick={() => { setEdition(null); setErreur('') }}>Annuler</button></div>
      </fieldset>
    </form>}
    {attente && <p role="status">Chargement…</p>}
    <div className="table">
      <table>
        <thead><tr><th>Nom</th><th>E-mail</th><th>Rôle</th><th>Actions</th></tr></thead>
        <tbody>{comptes.map(compte => <tr key={compte.id}>
          <td>{compte.nom}{compte.id === String(profil.id) && <span className="vous"> (toi)</span>}</td>
          <td>{compte.email}</td><td>{libelleRole(compte.role)}</td>
          <td><div className="actions">
            <button className="secondaire" disabled={attente} onClick={() => {
              setErreur(''); setInfo(''); setEdition({ ...compte, motDePasse: '' })
            }}>Modifier</button>
            {compte.id !== String(profil.id) && <button className="danger" disabled={attente} onClick={() => supprimer(compte)}>Supprimer</button>}
          </div></td>
        </tr>)}</tbody>
      </table>
    </div>
  </section>
}

function libelleRole(role) {
  return role === 'ADMIN' ? 'Administrateur' : 'Membre'
}

function App() {
  const [jeton, setJeton] = useState(() => sessionStorage.getItem('atelier-jeton') || '')
  const [profil, setProfil] = useState(null)
  const [erreur, setErreur] = useState('')

  function deconnecter() {
    sessionStorage.removeItem('atelier-jeton')
    setJeton('')
    setProfil(null)
    setErreur('')
  }

  useEffect(() => {
    if (!jeton) return
    let actif = true
    requete('/api/profil', { jeton }).then(data => {
      if (actif) setProfil(data)
    }).catch(e => {
      if (!actif) return
      deconnecter()
      setErreur(e.message)
    })
    return () => { actif = false }
  }, [jeton])

  return <>
    <header><div className="barre">
      <span>Atelier 6 <span className="separateur">/</span> Gestion des comptes</span>
      {profil && <button className="secondaire" onClick={deconnecter}>Se déconnecter</button>}
    </div></header>
    <main>
      {erreur && <p className="erreur" role="alert">{erreur}</p>}
      {!jeton && <Connexion connecter={session => {
        sessionStorage.setItem('atelier-jeton', session.jeton)
        setErreur('')
        setProfil(session.profil)
        setJeton(session.jeton)
      }} />}
      {jeton && !profil && <p role="status">Chargement du profil…</p>}
      {profil && <section className="carte profil">
        <h1>Mon profil</h1>
        <dl><div><dt>Nom</dt><dd>{profil.nom}</dd></div>
          <div><dt>E-mail</dt><dd>{profil.email}</dd></div>
          <div><dt>Rôle</dt><dd>{libelleRole(profil.role)}</dd></div></dl>
      </section>}
      {profil?.role === 'ADMIN' && <Comptes profil={profil} jeton={jeton} deconnecter={deconnecter} actualiserProfil={setProfil} />}
    </main>
  </>
}

createRoot(document.getElementById('root')).render(<App />)
