-- Convite de grupo só entre conexões: os dois se seguem. Quem administra não insere
-- convite para um desconhecido, nem pela API nem direto no banco.

drop policy if exists "gestao convida" on public.chat_invites;
create policy "gestao convida" on public.chat_invites
  for insert with check (
    invited_by = auth.uid()
    and public.chat_is_manager(group_id)
    and not exists (select 1 from public.chat_members m
                     where m.group_id = chat_invites.group_id and m.user_id = chat_invites.user_id and m.banned_at is null)
    and exists (select 1 from public.user_follows going
                 where going.follower_id = auth.uid() and going.followee_id = chat_invites.user_id)
    and exists (select 1 from public.user_follows back
                 where back.follower_id = chat_invites.user_id and back.followee_id = auth.uid())
  );
