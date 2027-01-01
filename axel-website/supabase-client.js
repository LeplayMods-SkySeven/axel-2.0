// =====================================================================
// AXEL 2.0.0 — Supabase Cloud Adapter (Auth + DB + Storage + Realtime)
// Работает только когда заполнены url и anonKey в supabase-config.js
// =====================================================================
window.AxelCloud = (function () {
  let sb = null;
  let ready = false;
  let currentSession = null;
  let currentProfile = null;
  let channel = null;

  function cfg() {
    const c = window.AXEL_SUPABASE || {};
    return {
      url: String(c.url || '').trim().replace(/\/+$/, ''),
      anonKey: String(c.anonKey || '').trim()
    };
  }

  function isConfigured() {
    const c = cfg();
    return Boolean(c.url && c.anonKey && window.supabase && typeof window.supabase.createClient === 'function');
  }

  async function init(onChange) {
    if (!isConfigured()) return false;
    const c = cfg();
    sb = window.supabase.createClient(c.url, c.anonKey, {
      auth: { persistSession: true, autoRefreshToken: true }
    });
    ready = true;

    const { data } = await sb.auth.getSession();
    currentSession = data.session || null;
    if (currentSession) {
      currentProfile = await fetchProfile(currentSession.user.id);
      subscribeRealtime(onChange);
    }

    sb.auth.onAuthStateChange(async (_event, session) => {
      currentSession = session || null;
      if (currentSession) {
        currentProfile = await fetchProfile(currentSession.user.id);
        subscribeRealtime(onChange);
      } else {
        currentProfile = null;
        if (channel) { sb.removeChannel(channel); channel = null; }
      }
      if (typeof onChange === 'function') onChange();
    });

    return true;
  }

  function subscribeRealtime(onChange) {
    if (!sb || channel) return;
    channel = sb
      .channel('axel-live')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'applications' }, () => onChange && onChange('apps'))
      .on('postgres_changes', { event: '*', schema: 'public', table: 'application_messages' }, () => onChange && onChange('messages'))
      .on('postgres_changes', { event: '*', schema: 'public', table: 'support_tickets' }, () => onChange && onChange('tickets'))
      .subscribe();
  }

  async function fetchProfile(userId) {
    const { data, error } = await sb.from('profiles').select('*').eq('id', userId).maybeSingle();
    if (error) return null;
    return data;
  }

  function getProfile() { return currentProfile; }
  function getSession() { return currentSession; }
  function isAdmin() { return Boolean(currentProfile && currentProfile.role === 'admin'); }
  function isReady() { return ready; }

  async function signUp(username, email, password) {
    const { data, error } = await sb.auth.signUp({
      email,
      password,
      options: { data: { username } }
    });
    if (error) throw error;
    if (data.session) {
      currentSession = data.session;
      currentProfile = await fetchProfile(data.user.id);
    }
    return data;
  }

  async function signIn(emailOrNick, password) {
    let email = emailOrNick.trim();
    if (!email.includes('@')) {
      throw new Error('В облачном режиме Supabase вход выполняется по Email (укажи email из регистрации).');
    }
    const { data, error } = await sb.auth.signInWithPassword({ email, password });
    if (error) throw error;
    currentSession = data.session;
    currentProfile = await fetchProfile(data.user.id);
    return currentProfile;
  }

  async function signOut() {
    await sb.auth.signOut();
    currentSession = null;
    currentProfile = null;
  }

  async function uploadCosmetic(type, file) {
    if (!currentSession) throw new Error('Необходим вход');
    const path = `${currentSession.user.id}/${type}.png`;
    const { error: upErr } = await sb.storage.from('cosmetics').upload(path, file, {
      upsert: true,
      contentType: 'image/png',
      cacheControl: '0'
    });
    if (upErr) throw upErr;
    const { data } = sb.storage.from('cosmetics').getPublicUrl(path);
    const cacheBusted = data.publicUrl + '?t=' + Date.now();
    const field = type === 'skin' ? { skin_url: cacheBusted } : { cape_url: cacheBusted };
    const { error: pErr } = await sb.from('profiles').update(field).eq('id', currentSession.user.id);
    if (pErr) throw pErr;
    currentProfile = await fetchProfile(currentSession.user.id);
    return cacheBusted;
  }

  async function clearCosmetic(type) {
    if (!currentSession) return;
    await sb.storage.from('cosmetics').remove([`${currentSession.user.id}/${type}.png`]);
    const field = type === 'skin' ? { skin_url: '' } : { cape_url: '' };
    await sb.from('profiles').update(field).eq('id', currentSession.user.id);
    currentProfile = await fetchProfile(currentSession.user.id);
  }

  async function setSlimSkin(slim) {
    if (!currentSession) return;
    await sb.from('profiles').update({ slim_skin: !!slim }).eq('id', currentSession.user.id);
    currentProfile = await fetchProfile(currentSession.user.id);
  }

  async function fetchMyApplication() {
    if (!currentSession) return null;
    const { data: app, error } = await sb
      .from('applications')
      .select('*')
      .eq('user_id', currentSession.user.id)
      .maybeSingle();
    if (error || !app) return null;
    const { data: msgs } = await sb
      .from('application_messages')
      .select('*')
      .eq('application_id', app.id)
      .order('created_at', { ascending: true });
    return formatApp(app, msgs || []);
  }

  async function fetchAllApplications() {
    const { data: apps, error } = await sb
      .from('applications')
      .select('*')
      .order('created_at', { ascending: false });
    if (error || !apps) return [];
    const { data: msgs } = await sb
      .from('application_messages')
      .select('*')
      .order('created_at', { ascending: true });
    const byApp = {};
    (msgs || []).forEach(m => { (byApp[m.application_id] = byApp[m.application_id] || []).push(m); });
    return apps.map(a => formatApp(a, byApp[a.id] || []));
  }

  function formatApp(a, msgs) {
    return {
      id: a.code || a.id,
      uuid: a.id,
      userKey: a.user_id,
      nick: a.username,
      age: a.age,
      contact: a.contact,
      plan: a.plan,
      about: a.about,
      status: a.status,
      createdAt: new Date(a.created_at).toLocaleString('ru-RU'),
      messages: msgs.map(m => ({
        from: m.sender_role,
        author: m.sender_name,
        text: m.body,
        at: new Date(m.created_at).toLocaleString('ru-RU')
      }))
    };
  }

  async function submitApplication({ age, contact, plan, about }) {
    if (!currentSession || !currentProfile) throw new Error('Войди в аккаунт');
    const { data: app, error } = await sb
      .from('applications')
      .insert({
        user_id: currentSession.user.id,
        username: currentProfile.username,
        age, contact, plan, about, status: 'pending'
      })
      .select()
      .single();
    if (error) throw error;
    await sb.from('application_messages').insert({
      application_id: app.id,
      sender_id: currentSession.user.id,
      sender_name: currentProfile.username,
      sender_role: 'player',
      body: about
    });
    return fetchMyApplication();
  }

  async function sendMessage(applicationUuid, role, body) {
    if (!currentSession || !currentProfile) throw new Error('Войди в аккаунт');
    const senderName = role === 'admin' ? 'Администратор' : role === 'system' ? 'Система' : currentProfile.username;
    const { error } = await sb.from('application_messages').insert({
      application_id: applicationUuid,
      sender_id: currentSession.user.id,
      sender_name: senderName,
      sender_role: role,
      body
    });
    if (error) throw error;
  }

  async function setApplicationStatus(applicationUuid, status) {
    const { error } = await sb
      .from('applications')
      .update({ status, reviewed_by: currentSession.user.id, reviewed_at: new Date().toISOString() })
      .eq('id', applicationUuid);
    if (error) throw error;
    if (status === 'approved') {
      await sendMessage(applicationUuid, 'system', '🎉 Твоя заявка одобрена! Добро пожаловать на AXEL 2.0.0 — скачивай AXEL-Launcher-Setup.exe и входи в свой профиль в лаунчере!');
    } else if (status === 'rejected') {
      await sendMessage(applicationUuid, 'rejected', 'К сожалению, заявка отклонена. Можешь уточнить детали прямо в этом чате.');
    }
  }

  async function deleteApplication(applicationUuid) {
    await sb.from('applications').delete().eq('id', applicationUuid);
  }

  async function submitTicket({ nick, contact, topic, message }) {
    const { data, error } = await sb.from('support_tickets').insert({
      user_id: currentSession ? currentSession.user.id : null,
      nick, contact, topic, message
    }).select().single();
    if (error) throw error;
    return data;
  }

  async function fetchTickets() {
    const { data, error } = await sb.from('support_tickets').select('*').order('created_at', { ascending: false });
    if (error || !data) return [];
    return data.map(t => ({
      id: t.code || t.id,
      uuid: t.id,
      nick: t.nick,
      contact: t.contact,
      topic: t.topic,
      msg: t.message,
      status: t.status,
      reply: t.admin_reply || '',
      createdAt: new Date(t.created_at).toLocaleString('ru-RU')
    }));
  }

  async function replyTicket(uuid, reply) {
    await sb.from('support_tickets').update({
      admin_reply: reply, status: 'done', replied_at: new Date().toISOString()
    }).eq('id', uuid);
  }

  async function deleteTicket(uuid) {
    await sb.from('support_tickets').delete().eq('id', uuid);
  }

  return {
    init, isConfigured, isReady, isAdmin,
    getProfile, getSession,
    signUp, signIn, signOut,
    uploadCosmetic, clearCosmetic, setSlimSkin,
    fetchMyApplication, fetchAllApplications, submitApplication,
    sendMessage, setApplicationStatus, deleteApplication,
    submitTicket, fetchTickets, replyTicket, deleteTicket
  };
})();
