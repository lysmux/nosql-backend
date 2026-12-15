import { setTimeout as delay } from 'node:timers/promises';

const baseUrl = (process.env.API_BASE_URL ?? 'http://localhost:8080').replace(/\/$/, '');
const password = process.env.DEMO_PASSWORD;
if (!password) throw new Error('Set DEMO_PASSWORD before seeding demo data');
const runId = new Date().toISOString().replace(/[:.]/g, '-');
const startedAt = new Date(Date.now() - 1000).toISOString();
const summary = { registered: 0, reusedUsers: 0, restaurants: 0, menuItems: 0, orders: {}, delivered: 0 };

class Client {
  cookie = '';

  async request(path, method = 'GET', body, allowed = []) {
    const response = await fetch(`${baseUrl}${path}`, {
      method,
      headers: {
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...(this.cookie ? { Cookie: this.cookie } : {}),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: AbortSignal.timeout(30000),
    });
    const cookie = response.headers.get('set-cookie');
    if (cookie) this.cookie = cookie.split(';')[0];
    const raw = await response.text();
    if (!response.ok && !allowed.includes(response.status)) {
      throw new Error(`${method} ${path}: HTTP ${response.status}: ${raw.slice(0, 1000)}`);
    }
    return { status: response.status, data: raw ? JSON.parse(raw) : null };
  }

  async get(path) { return (await this.request(path)).data; }
  async post(path, body) { return (await this.request(path, 'POST', body)).data; }
  async patch(path, body) { return (await this.request(path, 'PATCH', body)).data; }
}

async function account(role, number) {
  const client = new Client();
  const email = `demo-${role}-${String(number).padStart(2, '0')}@example.test`;
  const registration = await client.request('/auth/register', 'POST', {
    name: `Demo ${role} ${number}`, email, password,
  }, [409]);
  summary[registration.status === 409 ? 'reusedUsers' : 'registered']++;
  const session = await client.post('/auth/login', { email, password });
  return { client, email, userId: session.userId };
}

async function restaurantsFor(owner) {
  const result = [];
  for (let page = 0; ; page++) {
    const batch = await owner.client.get(`/restaurants?mine=true&page=${page}&size=100`);
    result.push(...batch.items);
    if (page + 1 >= batch.totalPages) return result;
  }
}

const menus = [
  [['Margherita pizza', 590], ['Mushroom pizza', 690], ['Tomato soup', 290], ['Green salad', 320], ['Lemonade', 180], ['Tiramisu', 350]],
  [['Salmon bowl', 790], ['Tofu bowl', 540], ['Miso soup', 240], ['Cucumber rolls', 310], ['Green tea', 140], ['Mochi', 260]],
  [['Classic burger', 490], ['Bean burger', 450], ['French fries', 220], ['Coleslaw', 190], ['Berry juice', 160], ['Cheesecake', 330]],
];

async function restaurant(owner, index) {
  const name = ['Demo Stone Oven', 'Demo Bamboo Kitchen', 'Demo City Diner'][index];
  let value = (await restaurantsFor(owner)).find(item => item.name === name);
  if (!value) value = await owner.client.post('/restaurants', { name });
  summary.restaurants++;
  const path = `/restaurants/${value.restaurantId}/menu-items`;
  const existing = await owner.client.get(`${path}?includeUnavailable=true`);
  const items = [];
  for (const [itemName, price] of menus[index]) {
    let item = existing.find(candidate => candidate.name === itemName);
    if (item) item = await owner.client.patch(`${path}/${item.menuItemId}`, { price, available: true });
    else item = await owner.client.post(path, { name: itemName, price, description: `Demo dish from ${name}`, available: true });
    items.push(item);
    summary.menuItems++;
  }
  await owner.client.post(path, { name: `Seasonal special ${runId}`, price: 880, available: false });
  const archived = await owner.client.post(path, { name: `Archived special ${runId}`, price: 120 });
  await owner.client.request(`${path}/${archived.menuItemId}`, 'DELETE');
  await owner.client.patch(`/restaurants/${value.restaurantId}`, { name });
  for (let visit = 0; visit < 5 + index * 3; visit++) await owner.client.post(`/restaurants/${value.restaurantId}/visits`);
  return { ...value, owner, items };
}

async function deliver(order, customer, couriers) {
  for (let attempt = 0; attempt < 20; attempt++) {
    const current = await customer.client.get(`/orders/${order.orderId}`);
    const courier = couriers.find(candidate => candidate.userId === current.courierId);
    if (courier) {
      await courier.client.post(`/orders/${order.orderId}/pickup`);
      await courier.client.post(`/orders/${order.orderId}/deliver`);
      return true;
    }
    await delay(1500);
  }
  console.warn(`Delivery skipped: no demo courier assigned to order ${order.orderId}`);
  return false;
}

async function main() {
  console.log(`Seeding demo data through ${baseUrl}; run ${runId}`);
  const owners = [];
  const couriers = [];
  const customers = [];
  for (let i = 1; i <= 3; i++) owners.push(await account('owner', i));
  for (let i = 1; i <= 2; i++) {
    const courier = await account('courier', i);
    await courier.client.request('/users/me/courier-mode', 'PUT', { enabled: true });
    couriers.push(courier);
  }
  for (let i = 1; i <= 31; i++) customers.push(await account('customer', i));
  console.log('Demo accounts ready: 36');
  const restaurants = [];
  for (let i = 0; i < owners.length; i++) restaurants.push(await restaurant(owners[i], i));
  const richRestaurant = restaurants[0];
  for (let i = 0; i < 45; i++) {
    await owners[0].client.patch(`/restaurants/${richRestaurant.restaurantId}/menu-items/${richRestaurant.items[0].menuItemId}`, {
      description: `Demo menu revision ${runId} ${i + 1}`,
    });
  }
  for (let i = 0; i < 30; i++) {
    const place = restaurants[i % restaurants.length];
    const customer = customers[i % customers.length];
    let order = await customer.client.post('/orders', {
      restaurantId: place.restaurantId,
      items: [{ menuItemId: place.items[i % 4].menuItemId, quantity: i % 3 + 1 }, { menuItemId: place.items[4].menuItemId, quantity: 1 }],
      deliveryAddress: `Demo Avenue ${i + 1}, apartment ${i + 10}; run ${runId}`,
    });
    const path = `/orders/${order.orderId}`;
    if (i < 4) {
      await place.owner.client.post(`${path}/start-preparation`);
      order = await place.owner.client.post(`${path}/mark-ready`);
      if (await deliver(order, customer, couriers)) summary.delivered++;
    } else if (i % 5 === 1) {
      await customer.client.post(`${path}/cancel`);
    } else if (i % 5 >= 2) {
      await place.owner.client.post(`${path}/start-preparation`);
      if (i % 5 >= 3) await place.owner.client.post(`${path}/mark-ready`);
      if (i % 5 === 4) await place.owner.client.post(`${path}/cancel`);
    }
    order = await customer.client.get(path);
    summary.orders[order.status] = (summary.orders[order.status] ?? 0) + 1;
  }
  const admin = owners[0].client;
  const users = await admin.get('/admin/users?size=20');
  if (!users.nextCursor) throw new Error('User pagination verification failed: missing nextCursor');
  const nextUsers = await admin.get(`/admin/users?size=20&cursor=${encodeURIComponent(users.nextCursor)}`);
  if (!nextUsers.items.length) throw new Error('User pagination verification failed: empty second page');
  const period = new URLSearchParams({ from: startedAt, until: new Date(Date.now() + 1000).toISOString(), size: '20' });
  const eventPath = `/admin/events/users/${owners[0].userId}`;
  const events = await admin.get(`${eventPath}?${period}`);
  if (!events.nextCursor) throw new Error('Event pagination verification failed: missing nextCursor');
  period.set('cursor', events.nextCursor);
  const nextEvents = await admin.get(`${eventPath}?${period}`);
  if (!nextEvents.items.length) throw new Error('Event pagination verification failed: empty second page');
  console.log(JSON.stringify({ runId, ...summary, verifiedUserPages: [users.items.length, nextUsers.items.length], verifiedEventPages: [events.items.length, nextEvents.items.length], login: { email: owners[0].email, password }, eventRichOwnerId: owners[0].userId }, null, 2));
}

main().catch(error => {
  console.error(`Demo seed failed: ${error.message}`);
  process.exitCode = 1;
});
