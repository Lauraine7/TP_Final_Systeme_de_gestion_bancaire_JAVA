import { expect, it, describe, beforeAll } from 'vitest';
const request = require('supertest');
const app = require('../../index');
const prisma = require('../../prismaClient');
const bcrypt = require('bcrypt');
const auth = require('../../auth');

describe('Tests d\'Intégration API pour 100% Coverage', () => {
    let userToken, userAccountId, adminToken, otherToken, otherId, saToken;

    beforeAll(async () => {
        await prisma.transaction.deleteMany({});
        await prisma.account.deleteMany({});
        await prisma.user.deleteMany({});

        // Créer utilisateur standard
        const signup = await request(app).post('/signup').send({ email: 'u@t.com', password: 'p', nom: 'U', prenom: 'U' });
        userAccountId = signup.body.user.accountId;
        const login = await request(app).post('/login').send({ email: 'u@t.com', password: 'p' });
        userToken = login.body.token;

        // Créer second utilisateur (pour transferts inter-banque)
        const otherSignup = await request(app).post('/signup').send({ email: 'other@t.com', password: 'p', nom: 'O', prenom: 'O', codeBanque: 'ECO' });
        otherId = otherSignup.body.user.accountId;
        const otherLogin = await request(app).post('/login').send({ email: 'other@t.com', password: 'p' });
        otherToken = otherLogin.body.token;

        // Créer SUPERADMIN
        const saUser = await prisma.user.create({
            data: { email: 'sa@a.com', password: bcrypt.hashSync('p', 10), role: 'SUPERADMIN' }
        });
        await prisma.account.create({
            data: { id: 999, nom: 'SUPER', prenom: 'ADMIN', email: 'sa@a.com', typeCompte: 'service', codeBanque: 'CENTRAL', solde: 0, statut: 'actif', userId: saUser.id }
        });
        const saLogin = await request(app).post('/login').send({ email: 'sa@a.com', password: 'p' });
        saToken = saLogin.body.token;

        // Créer ADMIN via SUPERADMIN
        await request(app).post('/admin/signup').set('Authorization', `Bearer ${saToken}`).send({ email: 'a@a.com', password: 'p' });
        const aLogin = await request(app).post('/login').send({ email: 'a@a.com', password: 'p' });
        adminToken = aLogin.body.token;
    });

    it('1. Routes de base et documentation', async () => {
        await request(app).get('/');
        await request(app).get('/api-docs/');
        const acc404 = await request(app).get('/comptes/999999').set('Authorization', `Bearer ${adminToken}`);
        expect(acc404.status).toBe(404);
    });

    it('2. Cycle Auth et Comptes', async () => {
        const badSignup = await request(app).post('/signup').send({});
        expect(badSignup.status).toBe(400);

        await request(app).get('/comptes').set('Authorization', `Bearer ${adminToken}`);
        await request(app).get(`/comptes/${userAccountId}`).set('Authorization', `Bearer ${userToken}`);
        await request(app).get(`/comptes/${userAccountId}/solde`).set('Authorization', `Bearer ${userToken}`);
        const solde404 = await request(app).get('/comptes/999999/solde').set('Authorization', `Bearer ${adminToken}`);
        expect(solde404.status).toBe(404);
    });

    it('3. Transactions et Erreurs', async () => {
        await request(app).post(`/comptes/${userAccountId}/depot`).set('Authorization', `Bearer ${userToken}`).send({ montant: 1000 });
        const dep404 = await request(app).post('/comptes/999999/depot').set('Authorization', `Bearer ${adminToken}`).send({ montant: 100 });
        expect(dep404.status).toBe(404);
        const dep400 = await request(app).post(`/comptes/${userAccountId}/depot`).set('Authorization', `Bearer ${userToken}`).send({ montant: -100 });
        expect(dep400.status).toBe(400);

        await request(app).post(`/comptes/${userAccountId}/retrait`).set('Authorization', `Bearer ${userToken}`).send({ montant: 100 });
        const ret422 = await request(app).post(`/comptes/${userAccountId}/retrait`).set('Authorization', `Bearer ${userToken}`).send({ montant: 999999 });
        expect(ret422.status).toBe(422);
        const ret404 = await request(app).post('/comptes/999999/retrait').set('Authorization', `Bearer ${adminToken}`).send({ montant: 100 });
        expect(ret404.status).toBe(404);
        const ret400 = await request(app).post(`/comptes/${userAccountId}/retrait`).set('Authorization', `Bearer ${userToken}`).send({ montant: -100 });
        expect(ret400.status).toBe(400);

        const trans404 = await request(app).get('/comptes/999999/transactions').set('Authorization', `Bearer ${adminToken}`);
        expect(trans404.status).toBe(404);

        const transSuccess = await request(app).get(`/comptes/${userAccountId}/transactions`).set('Authorization', `Bearer ${userToken}`);
        expect(transSuccess.status).toBe(200);
        expect(transSuccess.body.transactions).toBeDefined();
    });

    it('4. Transferts et Erreurs', async () => {
        await request(app).post('/transfert').set('Authorization', `Bearer ${userToken}`).send({ expediteurId: userAccountId, destinataireId: 0, montant: 100 });
        const t422 = await request(app).post('/transfert').set('Authorization', `Bearer ${userToken}`).send({ expediteurId: userAccountId, destinataireId: 0, montant: 999999 });
        expect(t422.status).toBe(422);

        // Inter-bank insufficient funds
        const tInter422 = await request(app).post('/transfert').set('Authorization', `Bearer ${otherToken}`).send({ expediteurId: otherId, destinataireId: userAccountId, montant: 1000 });
        expect(tInter422.status).toBe(422);

        const t404 = await request(app).post('/transfert').set('Authorization', `Bearer ${adminToken}`).send({ expediteurId: 999999, destinataireId: 0, montant: 100 });
        expect(t404.status).toBe(404);

        // Intra-bank insufficient funds (same bank, no fee)
        const intraSignup = await request(app).post('/signup').send({ email: 'intra@t.com', password: 'p', nom: 'I', prenom: 'I', codeBanque: 'UBA' });
        const intraId = intraSignup.body.user.accountId;
        const intraLogin = await request(app).post('/login').send({ email: 'intra@t.com', password: 'p' });
        const intraToken = intraLogin.body.token;
        await request(app).post(`/comptes/${intraId}/depot`).set('Authorization', `Bearer ${intraToken}`).send({ montant: 500 });
        const tIntraInsuf = await request(app).post('/transfert').set('Authorization', `Bearer ${intraToken}`).send({ expediteurId: intraId, destinataireId: userAccountId, montant: 999999 });
        expect(tIntraInsuf.status).toBe(422);

        // Account status branches
        await prisma.account.update({ where: { id: userAccountId }, data: { statut: 'suspendu' } });
        const tSusp = await request(app).post('/transfert').set('Authorization', `Bearer ${userToken}`).send({ expediteurId: userAccountId, destinataireId: 0, montant: 10 });
        expect(tSusp.status).toBe(400);
        await prisma.account.update({ where: { id: userAccountId }, data: { statut: 'actif' } });

        await prisma.account.update({ where: { id: 0 }, data: { statut: 'suspendu' } });
        const tDestSusp = await request(app).post('/transfert').set('Authorization', `Bearer ${userToken}`).send({ expediteurId: userAccountId, destinataireId: 0, montant: 10 });
        expect(tDestSusp.status).toBe(400);
        await prisma.account.update({ where: { id: 0 }, data: { statut: 'actif' } });
    });

    it('5. Admin Routes et Middlewares', async () => {
        await request(app).get('/admin/statistiques').set('Authorization', `Bearer ${adminToken}`);
        await request(app).get('/admin/comptes').set('Authorization', `Bearer ${adminToken}`);
        await request(app).get('/admin/comptes?type=USER').set('Authorization', `Bearer ${adminToken}`);
        await request(app).get('/admin/comptes?type=ADMIN').set('Authorization', `Bearer ${adminToken}`);
        await request(app).patch(`/admin/comptes/${userAccountId}`).set('Authorization', `Bearer ${adminToken}`).send({ nom: 'X' });
        const adminDel = await request(app).delete(`/admin/comptes/${userAccountId}`).set('Authorization', `Bearer ${adminToken}`);
        expect(adminDel.status).toBe(200);

        // Admin comptes creation error cases
        const badCreate = await request(app).post('/admin/comptes').set('Authorization', `Bearer ${adminToken}`).send({});
        expect(badCreate.status).toBe(400);

        // Success case for admin creation
        const okCreate = await request(app).post('/admin/comptes').set('Authorization', `Bearer ${adminToken}`).send({ nom: 'S', prenom: 'S', email: 'success@t.com' });
        expect(okCreate.status).toBe(201);

        const dupRes = await request(app).post('/admin/comptes').set('Authorization', `Bearer ${adminToken}`).send({ nom: 'A', prenom: 'A', email: 'a@a.com' });
        expect(dupRes.status).toBe(409);

        // Additional error cases for 100%
        await request(app).post('/login').send({ email: 'u@t.com', password: 'wrong' });
        await request(app).post('/admin/signup').set('Authorization', `Bearer ${saToken}`).send({});

        // Branch coverage: error with message not containing "existe déjà" in POST /admin/comptes
        const bankError = await request(app).post('/admin/comptes').set('Authorization', `Bearer ${adminToken}`).send({ nom: 'B', prenom: 'B', email: 'bank@t.com', codeBanque: 'INVALID' });
        expect(bankError.status).toBe(400);

        // Branch coverage: error with message not containing "introuvable" in DELETE /comptes/:id (banque centrale)
        const delCentral = await request(app).delete('/comptes/0').set('Authorization', `Bearer ${adminToken}`);
        expect(delCentral.status).toBe(400);

        const del400 = await request(app).delete('/admin/comptes/999999').set('Authorization', `Bearer ${adminToken}`);
        expect(del400.status).toBe(404);

        const patch400 = await request(app).patch('/admin/comptes/999999').set('Authorization', `Bearer ${adminToken}`).send({ nom: 'Fail' });
        expect(patch400.status).toBe(404);

        // Admin tries to delete/modify another admin's account (403)
        const anotherAdmin = await auth.createAdmin({ email: 'admin2@t.com', password: 'p' });
        const a2Login = await request(app).post('/login').send({ email: 'admin2@t.com', password: 'p' });
        const a2Id = anotherAdmin.account.id;
        const patchAdminBlocked = await request(app).patch(`/admin/comptes/${a2Id}`).set('Authorization', `Bearer ${adminToken}`).send({ nom: 'Hacked' });
        expect(patchAdminBlocked.status).toBe(403);
        const delAdminBlocked = await request(app).delete(`/admin/comptes/${a2Id}`).set('Authorization', `Bearer ${adminToken}`);
        expect(delAdminBlocked.status).toBe(403);

        // Admin tries to delete CENTRAL BANK (catch block 400)
        const delBank = await request(app).delete('/admin/comptes/0').set('Authorization', `Bearer ${adminToken}`);
        expect(delBank.status).toBe(400);

        // Trigger PATCH catch block with invalid Prisma data
        const patchAcc = await request(app).post('/signup').send({ email: 'patchme@t.com', password: 'p', nom: 'P', prenom: 'P' });
        const patchAccId = patchAcc.body.user.accountId;
        const patchCatch = await request(app).patch(`/admin/comptes/${patchAccId}`).set('Authorization', `Bearer ${adminToken}`).send({ solde: 'not-a-number' });
        expect(patchCatch.status).toBe(400);

        // Delete endpoint success
        const tempUser = await request(app).post('/signup').send({ email: 'temp@t.com', password: 'p', nom: 'T', prenom: 'T' });
        const tempId = tempUser.body.user.accountId;
        const delSuccess = await request(app).delete(`/comptes/${tempId}`).set('Authorization', `Bearer ${adminToken}`);
        expect(delSuccess.status).toBe(200);

        const del404_2 = await request(app).delete('/comptes/999999').set('Authorization', `Bearer ${adminToken}`);
        expect(del404_2.status).toBe(404);

        // Access checks
        const denied = await request(app).get('/admin/statistiques').set('Authorization', `Bearer ${userToken}`);
        expect(denied.status).toBe(403);
        const noToken = await request(app).get('/admin/statistiques');
        expect(noToken.status).toBe(401);
        const invToken = await request(app).get('/admin/statistiques').set('Authorization', 'Bearer invalid');
        expect(invToken.status).toBe(403);
    });

});
