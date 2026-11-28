import axios, { type AxiosResponse } from 'axios'
import type { User, UserHasWeblog } from '@/types'
import { VITE_PUBLIC_PATH as APP_BASE_PATH } from '@/api/publicPath'

const VITE_PUBLIC_PATH = APP_BASE_PATH  + '/admin/rest/useradmin'

export function loadUser(userId: string): Promise<User> {
  return axios
    .get(APP_BASE_PATH  + '/authoring/rest/userprofile/' + userId)
    .then((response) => response.data)
}

export function processRegistration(userId: string, command: string): Promise<AxiosResponse<void>> {
  return axios.post(`${VITE_PUBLIC_PATH}/registrationapproval/${userId}/${command}`)
}

export function getPendingRegistrations(): Promise<AxiosResponse<Array<User>>> {
  return axios.get(`${VITE_PUBLIC_PATH}/registrationapproval`)
}

export function getUserData(userId: string): Promise<AxiosResponse<User>> {
  return axios.get(`${VITE_PUBLIC_PATH}/user/${userId}`)
}

export function loadUserWeblogs(userId: string): Promise<AxiosResponse<Array<UserHasWeblog>>> {
  return axios.get(`${VITE_PUBLIC_PATH}/user/${userId}/weblogs`)
}

export function updateUser(userId: string, user: User): Promise<AxiosResponse<User>> {
  return axios.put(`${VITE_PUBLIC_PATH}/user/${userId}`, user)
}

export function loadUserList(): Promise<User[]> {
  return axios
    .get(APP_BASE_PATH  + '/admin/rest/useradmin/userlist')
    .then((response) => response.data)
}

export function saveUser(userId: string, user: User): Promise<User> {
  return axios.post(
      APP_BASE_PATH  + '/authoring/rest/userprofile/' + userId,
    user
  ).then((response) => response.data)
}

export function registerUser(user: User): Promise<User> {
  return axios
    .post(APP_BASE_PATH + '/register/rest/registeruser', user)
    .then((response) => response.data)
}

export function setUserWeblogAffiliation(
  userId: string,
  weblogId: string,
  role: string
): Promise<AxiosResponse<string>> {
  return axios.post(
    `${VITE_PUBLIC_PATH}/authoring/rest/weblog/${weblogId}/user/${userId}/weblogRole/${role}/associate`
  )
}
